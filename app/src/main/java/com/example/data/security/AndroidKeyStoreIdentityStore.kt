package com.example.data.security

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.security.DeviceIdentityHandle
import com.example.security.HpkeKeyStoreBackend
import com.example.security.IdentityKeyAlgorithm
import com.example.security.KeyStoreBackend
import com.example.security.PeerPublicIdentity
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityConstants
import com.google.crypto.tink.Aead
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeystoreKmsClient
import com.google.crypto.tink.subtle.Ed25519Sign
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.KeyStoreException
import java.security.NoSuchProviderException
import java.security.SecureRandom
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * فراهم‌کننده کلید اصلی AEAD برای پیچیدن (wrapping) کلیدهای Ed25519 در حال سکون.
 * - در دستگاه واقعی اندروید: [AndroidKeyStoreMasterAeadProvider] از کلید سخت‌افزاری AES-256-GCM
 *   درون `AndroidKeyStore` (از طریق Tink `AndroidKeystoreKmsClient`) استفاده می‌کند.
 * - در آزمون‌های Robolectric/JVM (که TEE/StrongBox واقعی ندارند): می‌توان AEAD محلی تزریق کرد
 *   تا رمزنگاری در حال سکون، قید AAD، عدم ذخیره متن ساده و بازیابی کامل پس از بازگشایی آزموده شود.
 */
fun interface MasterKeyAeadProvider {
    fun getOrCreateMasterAead(masterKeyAlias: String): Aead
}

/**
 * پیاده‌سازی تولیدی [MasterKeyAeadProvider] با استفاده از `AndroidKeyStore` و Google Tink 1.16.0.
 */
class AndroidKeyStoreMasterAeadProvider : MasterKeyAeadProvider {
    override fun getOrCreateMasterAead(masterKeyAlias: String): Aead {
        AeadConfig.register()
        val keyUri = "android-keystore://$masterKeyAlias"
        return AndroidKeystoreKmsClient.getOrGenerateNewAeadKey(keyUri)
    }
}

/**
 * ارائه‌دهنده باز کردن `KeyStore` سخت‌افزاری اندروید برای جداسازی منطق حذف/بررسی از محیط آزمون JVM.
 */
fun interface AndroidKeyStoreProvider {
    fun open(): KeyStore
}

/**
 * پیاده‌سازی پیش‌فرض تولیدی برای باز کردن `AndroidKeyStore`.
 */
object DefaultAndroidKeyStoreProvider : AndroidKeyStoreProvider {
    override fun open(): KeyStore =
        KeyStore.getInstance(AndroidKeyStoreIdentityStore.ANDROID_KEYSTORE_PROVIDER).apply { load(null) }
}

/**
 * نتیجه صریح عملیات حذف کلید هویت یا جفت‌کلید HPKE:
 * - [Deleted]: حذف متادیتا (و در صورت وجود، ورودی سخت‌افزاری) با موفقیت تأیید شد.
 * - [MetadataDeletedKeyStoreUnavailable]: متادیتا به‌صورت هم‌گام حذف شد اما ارائه‌دهنده
 *   `AndroidKeyStore` در این محیط در دسترس نیست (مانند JVM/Robolectric بدون TEE).
 * - [MetadataDeleteFailed]: ذخیره هم‌گام (`commit()`) برای پاک‌سازی متادیتا ناموفق بود.
 * - [HardwareDeleteFailed]: ارائه‌دهنده `AndroidKeyStore` در دسترس بوده اما حذف یا بررسی
 *   ورودی سخت‌افزاری ناموفق بوده یا alias پس از حذف همچنان باقی مانده است (وضعیت alias یتیم).
 */
sealed interface KeyDeletionResult {
    val alias: String

    data class Deleted(
        override val alias: String,
        val hardwareEntryRemoved: Boolean
    ) : KeyDeletionResult

    data class MetadataDeletedKeyStoreUnavailable(
        override val alias: String,
        val cause: Throwable
    ) : KeyDeletionResult

    data class MetadataDeleteFailed(
        override val alias: String
    ) : KeyDeletionResult

    data class HardwareDeleteFailed(
        override val alias: String,
        val keystoreAlias: String,
        val aliasStillPresent: Boolean,
        val cause: Throwable? = null
    ) : KeyDeletionResult
}

/**
 * آداپتور تولیدی اندروید برای [KeyStoreBackend] با ایزوله‌سازی کامل از موتور خالص `com.example.security`:
 *
 * 1. **حالت `ECDSA_P256` (هم‌راستا با `docs/PHASES.md` و `docs/ARCHITECTURE.md`):**
 *    کلید خصوصی `secp256r1` مستقیماً درون سخت‌افزار `AndroidKeyStore` (`PURPOSE_SIGN | PURPOSE_VERIFY`,
 *    `DIGEST_SHA256`) تولید و نگهداری می‌شود و **هرگز** به حافظه برنامه یا دیسک استخراج نمی‌شود.
 * 2. **حالت `ED25519` (کلید Tink Ed25519 پیچیده‌شده با کلید اصلی AndroidKeyStore):**
 *    بذر ۳۲ بایتی Ed25519 با `SecureRandom` تولید و بلافاصله با کلید اصلی AES-256-GCM درون
 *    `AndroidKeyStore` (و AAD مقید به نام alias و نسخه قالب) رمزنگاری و در `SharedPreferences`
 *    خصوصی (`MODE_PRIVATE` و مستثنا از پشتیبان‌گیری ابری و انتقال دستگاه مطابق سیاست `STRICT_PRIVACY`)
 *    ذخیره می‌شود. هیچ کلید خصوصی به صورت متن ساده روی دیسک ذخیره نمی‌گردد.
 */
class AndroidKeyStoreIdentityStore(
    context: Context,
    private val prefsName: String = DEFAULT_PREFS_NAME,
    private val masterKeyAlias: String = DEFAULT_MASTER_KEY_ALIAS,
    private val masterAeadProvider: MasterKeyAeadProvider = AndroidKeyStoreMasterAeadProvider(),
    private val secureRandom: SecureRandom = SecureRandom(),
    private val keyStoreProvider: AndroidKeyStoreProvider = DefaultAndroidKeyStoreProvider,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : KeyStoreBackend, HpkeKeyStoreBackend {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    @Synchronized
    override fun getOrCreateIdentity(
        alias: String,
        algorithm: IdentityKeyAlgorithm
    ): DeviceIdentityHandle {
        require(alias.isNotBlank()) { "Key alias must not be blank" }
        loadIdentity(alias)?.let { existing ->
            require(existing.publicIdentity.algorithm == algorithm) {
                "Alias '$alias' already stores ${existing.publicIdentity.algorithm}, requested $algorithm"
            }
            return existing
        }
        return when (algorithm) {
            IdentityKeyAlgorithm.ED25519 -> createAndWrapEd25519(alias)
            IdentityKeyAlgorithm.ECDSA_P256 -> createHardwareBackedEcdsaP256(alias)
        }
    }

    @Synchronized
    override fun loadIdentity(alias: String): DeviceIdentityHandle? {
        require(alias.isNotBlank()) { "Key alias must not be blank" }
        val storedAlgorithmName = prefs.getString(algKey(alias), null)
        if (storedAlgorithmName == IdentityKeyAlgorithm.ED25519.name) {
            return loadWrappedEd25519(alias)
        }
        if (storedAlgorithmName == IdentityKeyAlgorithm.ECDSA_P256.name) {
            return loadHardwareBackedEcdsaP256(alias)
        }
        return loadHardwareBackedEcdsaP256(alias)
    }

    @Synchronized
    override fun hasIdentity(alias: String): Boolean {
        if (prefs.contains(algKey(alias))) return true
        return when (val opened = openKeyStore()) {
            is KeyStoreOpenOutcome.Available -> try {
                opened.keyStore.containsAlias(keystoreAliasFor(alias))
            } catch (_: Exception) {
                false
            }
            is KeyStoreOpenOutcome.Unavailable,
            is KeyStoreOpenOutcome.Failed -> false
        }
    }

    override fun deleteIdentity(alias: String) {
        when (val result = deleteIdentityWithResult(alias)) {
            is KeyDeletionResult.Deleted,
            is KeyDeletionResult.MetadataDeletedKeyStoreUnavailable -> Unit
            is KeyDeletionResult.MetadataDeleteFailed -> throw IllegalStateException(
                "Failed to synchronously delete identity metadata for alias '${result.alias}'"
            )
            is KeyDeletionResult.HardwareDeleteFailed -> throw IllegalStateException(
                "Failed to delete AndroidKeyStore entry '${result.keystoreAlias}' for alias '${result.alias}' " +
                    "(aliasStillPresent=${result.aliasStillPresent})",
                result.cause
            )
        }
    }

    /**
     * نسخه صریح و نتیجه-محور [deleteIdentity]:
     * تفاوت «عدم وجود ارائه‌دهنده AndroidKeyStore» در محیط JVM/Robolectric را از
     * «خطای واقعی حذف یا باقی‌ماندن alias سخت‌افزاری» تفکیک می‌کند و هرگز در صورت
     * باقی‌ماندن alias پس از حذف، موفقیت جعلی برنمی‌گرداند.
     */
    // Synchronous commit() is required so key deletion metadata is flushed to disk immediately
    // before returning; async apply() could leave stale entries across abrupt restarts.
    @SuppressLint("ApplySharedPref")
    @Synchronized
    fun deleteIdentityWithResult(alias: String): KeyDeletionResult {
        require(alias.isNotBlank()) { "Key alias must not be blank" }
        val committed = prefs.edit()
            .remove(algKey(alias))
            .remove(wrappedSeedKey(alias))
            .remove(pubKey(alias))
            .commit()
        if (!committed) {
            return KeyDeletionResult.MetadataDeleteFailed(alias)
        }
        return deleteHardwareIdentityAlias(alias)
    }

    private fun deleteHardwareIdentityAlias(alias: String): KeyDeletionResult {
        val ksAlias = keystoreAliasFor(alias)
        val keyStore = when (val opened = openKeyStore()) {
            is KeyStoreOpenOutcome.Available -> opened.keyStore
            is KeyStoreOpenOutcome.Unavailable -> {
                return KeyDeletionResult.MetadataDeletedKeyStoreUnavailable(
                    alias = alias,
                    cause = opened.cause
                )
            }
            is KeyStoreOpenOutcome.Failed -> {
                // Provider exists (or failed unexpectedly while opening); fail closed as orphan-unknown.
                return KeyDeletionResult.HardwareDeleteFailed(
                    alias = alias,
                    keystoreAlias = ksAlias,
                    aliasStillPresent = true,
                    cause = opened.cause
                )
            }
        }

        val existedBefore = try {
            keyStore.containsAlias(ksAlias)
        } catch (ex: Exception) {
            return KeyDeletionResult.HardwareDeleteFailed(
                alias = alias,
                keystoreAlias = ksAlias,
                aliasStillPresent = true,
                cause = ex
            )
        }
        if (!existedBefore) {
            return KeyDeletionResult.Deleted(alias = alias, hardwareEntryRemoved = false)
        }

        var deleteError: Throwable? = null
        try {
            keyStore.deleteEntry(ksAlias)
        } catch (ex: Exception) {
            deleteError = ex
        }

        val aliasStillPresent = try {
            keyStore.containsAlias(ksAlias)
        } catch (ex: Exception) {
            if (deleteError == null) deleteError = ex
            true
        }

        if (deleteError != null || aliasStillPresent) {
            return KeyDeletionResult.HardwareDeleteFailed(
                alias = alias,
                keystoreAlias = ksAlias,
                aliasStillPresent = aliasStillPresent,
                cause = deleteError
            )
        }
        return KeyDeletionResult.Deleted(alias = alias, hardwareEntryRemoved = true)
    }

    @Synchronized
    override fun getOrCreateHpkeKeyPair(alias: String): PrivatePayloadSealer.HpkeRecipientKeyPair {
        require(alias.isNotBlank()) { "HPKE key alias must not be blank" }
        loadHpkeKeyPair(alias)?.let { return it }
        val masterAead = masterAeadProvider.getOrCreateMasterAead(masterKeyAlias)
        val generated = PrivatePayloadSealer.generateRecipientKeyPair()
        val wrappedKeyset = generated.serializeEncrypted(masterAead, buildHpkeWrapAad(alias))
        val publicKeyset = generated.exportPublicKeysetBytes()
        val committed = prefs.edit()
            .putString(hpkeWrappedKey(alias), Base64.encodeToString(wrappedKeyset, Base64.NO_WRAP))
            .putString(hpkePubKey(alias), Base64.encodeToString(publicKeyset, Base64.NO_WRAP))
            .commit()
        check(committed) { "Failed to persist wrapped HPKE keypair for alias '$alias'" }
        return generated
    }

    @Synchronized
    override fun loadHpkeKeyPair(alias: String): PrivatePayloadSealer.HpkeRecipientKeyPair? {
        require(alias.isNotBlank()) { "HPKE key alias must not be blank" }
        val wrappedB64 = prefs.getString(hpkeWrappedKey(alias), null) ?: return null
        val storedPubB64 = prefs.getString(hpkePubKey(alias), null) ?: return null
        val wrappedBytes = Base64.decode(wrappedB64, Base64.NO_WRAP)
        val storedPubBytes = Base64.decode(storedPubB64, Base64.NO_WRAP)
        val masterAead = masterAeadProvider.getOrCreateMasterAead(masterKeyAlias)
        val parsed = PrivatePayloadSealer.parseEncryptedRecipientKeyPair(
            encryptedKeysetBytes = wrappedBytes,
            masterAead = masterAead,
            associatedData = buildHpkeWrapAad(alias)
        ).getOrThrow()
        check(java.security.MessageDigest.isEqual(parsed.exportPublicKeysetBytes(), storedPubBytes)) {
            "Stored HPKE public key does not match unwrapped private keyset for alias '$alias'"
        }
        return parsed
    }

    override fun deleteHpkeKeyPair(alias: String) {
        when (val result = deleteHpkeKeyPairWithResult(alias)) {
            is KeyDeletionResult.Deleted,
            is KeyDeletionResult.MetadataDeletedKeyStoreUnavailable -> Unit
            is KeyDeletionResult.MetadataDeleteFailed -> throw IllegalStateException(
                "Failed to synchronously delete HPKE keypair metadata for alias '${result.alias}'"
            )
            is KeyDeletionResult.HardwareDeleteFailed -> throw IllegalStateException(
                "Failed to delete HPKE keypair alias '${result.keystoreAlias}' for alias '${result.alias}'",
                result.cause
            )
        }
    }

    /**
     * جفت‌کلیدهای HPKE به‌صورت keyset رمزنگاری‌شده با کلید اصلی مشترک AEAD در `SharedPreferences`
     * ذخیره می‌شوند؛ کلید اصلی مشترک نباید با حذف یک alias تکی پاک شود.
     */
    // Synchronous commit() is required so deleted HPKE key material cannot reappear on restart.
    @SuppressLint("ApplySharedPref")
    @Synchronized
    fun deleteHpkeKeyPairWithResult(alias: String): KeyDeletionResult {
        require(alias.isNotBlank()) { "HPKE key alias must not be blank" }
        val committed = prefs.edit()
            .remove(hpkeWrappedKey(alias))
            .remove(hpkePubKey(alias))
            .commit()
        return if (committed) {
            KeyDeletionResult.Deleted(alias = alias, hardwareEntryRemoved = false)
        } else {
            KeyDeletionResult.MetadataDeleteFailed(alias)
        }
    }

    // --- Suspend off-main-thread entry points (keep blocking commit()/KeyStore calls off UI thread) ---

    suspend fun getOrCreateIdentityOffMain(
        alias: String,
        algorithm: IdentityKeyAlgorithm = IdentityKeyAlgorithm.ED25519
    ): DeviceIdentityHandle = withContext(ioDispatcher) {
        getOrCreateIdentity(alias, algorithm)
    }

    suspend fun loadIdentityOffMain(alias: String): DeviceIdentityHandle? = withContext(ioDispatcher) {
        loadIdentity(alias)
    }

    suspend fun hasIdentityOffMain(alias: String): Boolean = withContext(ioDispatcher) {
        hasIdentity(alias)
    }

    suspend fun deleteIdentityOffMain(alias: String): KeyDeletionResult = withContext(ioDispatcher) {
        deleteIdentityWithResult(alias)
    }

    suspend fun getOrCreateHpkeKeyPairOffMain(alias: String): PrivatePayloadSealer.HpkeRecipientKeyPair =
        withContext(ioDispatcher) {
            getOrCreateHpkeKeyPair(alias)
        }

    suspend fun loadHpkeKeyPairOffMain(alias: String): PrivatePayloadSealer.HpkeRecipientKeyPair? =
        withContext(ioDispatcher) {
            loadHpkeKeyPair(alias)
        }

    suspend fun deleteHpkeKeyPairOffMain(alias: String): KeyDeletionResult = withContext(ioDispatcher) {
        deleteHpkeKeyPairWithResult(alias)
    }

    private fun createAndWrapEd25519(alias: String): DeviceIdentityHandle {
        val masterAead = masterAeadProvider.getOrCreateMasterAead(masterKeyAlias)
        val seed = ByteArray(SecurityConstants.ED25519_SEED_SIZE_BYTES).also(secureRandom::nextBytes)
        val keyPair = Ed25519Sign.KeyPair.newKeyPairFromSeed(seed)
        val publicKeyBytes = keyPair.publicKey.copyOf()
        val wrappedSeed = masterAead.encrypt(seed, buildWrapAad(alias))
        val signer = Ed25519Sign(keyPair.privateKey)
        // صفرسازی بلافاصله بذر خام در حافظه پس از پیچیدن با کلید اصلی AEAD
        seed.fill(0)

        val committed = prefs.edit()
            .putString(algKey(alias), IdentityKeyAlgorithm.ED25519.name)
            .putString(wrappedSeedKey(alias), Base64.encodeToString(wrappedSeed, Base64.NO_WRAP))
            .putString(pubKey(alias), Base64.encodeToString(publicKeyBytes, Base64.NO_WRAP))
            .commit()
        check(committed) { "Failed to persist wrapped Ed25519 identity for alias '$alias'" }

        val publicIdentity = PeerPublicIdentity.fromPublicKey(
            algorithm = IdentityKeyAlgorithm.ED25519,
            publicKeyBytes = publicKeyBytes
        )
        return object : DeviceIdentityHandle {
            override val publicIdentity: PeerPublicIdentity = publicIdentity
            override fun sign(data: ByteArray): ByteArray = signer.sign(data)
        }
    }

    private fun loadWrappedEd25519(alias: String): DeviceIdentityHandle? {
        val wrappedB64 = prefs.getString(wrappedSeedKey(alias), null) ?: return null
        val storedPubB64 = prefs.getString(pubKey(alias), null) ?: return null
        val wrappedBytes = Base64.decode(wrappedB64, Base64.NO_WRAP)
        val storedPubBytes = Base64.decode(storedPubB64, Base64.NO_WRAP)

        val masterAead = masterAeadProvider.getOrCreateMasterAead(masterKeyAlias)
        val unwrappedSeed = masterAead.decrypt(wrappedBytes, buildWrapAad(alias))
        val keyPair = Ed25519Sign.KeyPair.newKeyPairFromSeed(unwrappedSeed)
        val signer = Ed25519Sign(keyPair.privateKey)
        unwrappedSeed.fill(0)

        check(java.security.MessageDigest.isEqual(keyPair.publicKey, storedPubBytes)) {
            "Stored Ed25519 public key does not match unwrapped seed for alias '$alias'"
        }
        val publicIdentity = PeerPublicIdentity.fromPublicKey(
            algorithm = IdentityKeyAlgorithm.ED25519,
            publicKeyBytes = keyPair.publicKey
        )
        return object : DeviceIdentityHandle {
            override val publicIdentity: PeerPublicIdentity = publicIdentity
            override fun sign(data: ByteArray): ByteArray = signer.sign(data)
        }
    }

    // Synchronous commit() ensures the newly generated hardware-backed key's metadata matches
    // the Keystore entry atomically before returning to callers.
    @SuppressLint("ApplySharedPref")
    private fun createHardwareBackedEcdsaP256(alias: String): DeviceIdentityHandle {
        val ksAlias = keystoreAliasFor(alias)
        val spec = KeyGenParameterSpec.Builder(
            ksAlias,
            KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
        )
            .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
            .setDigests(KeyProperties.DIGEST_SHA256)
            .build()

        val kpg = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, ANDROID_KEYSTORE_PROVIDER)
        kpg.initialize(spec)
        val keyPair = kpg.generateKeyPair()

        val committed = prefs.edit()
            .putString(algKey(alias), IdentityKeyAlgorithm.ECDSA_P256.name)
            .putString(pubKey(alias), Base64.encodeToString(keyPair.public.encoded, Base64.NO_WRAP))
            .commit()
        check(committed) { "Failed to persist ECDSA P-256 identity metadata for alias '$alias'" }

        val publicIdentity = PeerPublicIdentity.fromPublicKey(
            algorithm = IdentityKeyAlgorithm.ECDSA_P256,
            publicKeyBytes = keyPair.public.encoded
        )
        return HardwareEcdsaIdentityHandle(
            keystoreAlias = ksAlias,
            publicIdentity = publicIdentity,
            keyStoreProvider = keyStoreProvider
        )
    }

    private fun loadHardwareBackedEcdsaP256(alias: String): DeviceIdentityHandle? {
        val opened = openKeyStore()
        val ks = (opened as? KeyStoreOpenOutcome.Available)?.keyStore ?: return null
        return try {
            val ksAlias = keystoreAliasFor(alias)
            val entry = ks.getEntry(ksAlias, null) as? KeyStore.PrivateKeyEntry ?: return null
            val publicIdentity = PeerPublicIdentity.fromPublicKey(
                algorithm = IdentityKeyAlgorithm.ECDSA_P256,
                publicKeyBytes = entry.certificate.publicKey.encoded
            )
            HardwareEcdsaIdentityHandle(
                keystoreAlias = ksAlias,
                publicIdentity = publicIdentity,
                keyStoreProvider = keyStoreProvider
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun openKeyStore(): KeyStoreOpenOutcome = try {
        KeyStoreOpenOutcome.Available(keyStoreProvider.open())
    } catch (ex: NoSuchProviderException) {
        KeyStoreOpenOutcome.Unavailable(ex)
    } catch (ex: KeyStoreException) {
        if (isProviderMissing(ex)) {
            KeyStoreOpenOutcome.Unavailable(ex)
        } else {
            KeyStoreOpenOutcome.Failed(ex)
        }
    } catch (ex: Exception) {
        KeyStoreOpenOutcome.Failed(ex)
    }

    private fun isProviderMissing(error: Throwable): Boolean {
        var current: Throwable? = error
        while (current != null) {
            if (current is NoSuchProviderException) return true
            // JDK KeyStore.getInstance("AndroidKeyStore") wraps NoSuchAlgorithmException in
            // KeyStoreException when no provider registers the AndroidKeyStore type (JVM/Robolectric).
            if (current is java.security.NoSuchAlgorithmException && error is KeyStoreException) {
                return true
            }
            current = current.cause
        }
        return false
    }

    private sealed interface KeyStoreOpenOutcome {
        data class Available(val keyStore: KeyStore) : KeyStoreOpenOutcome
        data class Unavailable(val cause: Throwable) : KeyStoreOpenOutcome
        data class Failed(val cause: Throwable) : KeyStoreOpenOutcome
    }

    private class HardwareEcdsaIdentityHandle(
        private val keystoreAlias: String,
        override val publicIdentity: PeerPublicIdentity,
        private val keyStoreProvider: AndroidKeyStoreProvider
    ) : DeviceIdentityHandle {
        override fun sign(data: ByteArray): ByteArray {
            val ks = keyStoreProvider.open()
            val entry = ks.getEntry(keystoreAlias, null) as KeyStore.PrivateKeyEntry
            val signature = Signature.getInstance("SHA256withECDSA")
            signature.initSign(entry.privateKey)
            signature.update(data)
            return signature.sign()
        }
    }

    private fun buildWrapAad(alias: String): ByteArray =
        "JAMBAZI-ANDROID-IDSTORE-V1:$alias:${IdentityKeyAlgorithm.ED25519.name}".toByteArray(Charsets.UTF_8)

    private fun buildHpkeWrapAad(alias: String): ByteArray =
        "JAMBAZI-ANDROID-HPKESTORE-V1:$alias:X25519-HPKE".toByteArray(Charsets.UTF_8)

    private fun keystoreAliasFor(alias: String): String = "jambazi_id_ecdsa_$alias"
    private fun algKey(alias: String): String = "id_alg_$alias"
    private fun wrappedSeedKey(alias: String): String = "id_wrapped_seed_$alias"
    private fun pubKey(alias: String): String = "id_pub_$alias"
    private fun hpkeWrappedKey(alias: String): String = "hpke_wrapped_$alias"
    private fun hpkePubKey(alias: String): String = "hpke_pub_$alias"

    companion object {
        const val DEFAULT_PREFS_NAME: String = "jambazi_encrypted_identity_store"
        const val DEFAULT_MASTER_KEY_ALIAS: String = "jambazi_identity_master_aead_v1"
        internal const val ANDROID_KEYSTORE_PROVIDER: String = "AndroidKeyStore"
    }
}
