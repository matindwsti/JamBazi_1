package com.example.data.security

import android.content.Context
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import com.example.security.DeterministicSecurityRandom
import com.example.security.IdentityKeyAlgorithm
import com.example.security.IdentitySignatureVerifier
import com.google.crypto.tink.subtle.AesGcmJce
import java.io.InputStream
import java.io.OutputStream
import java.security.GeneralSecurityException
import java.security.Key
import java.security.KeyStore
import java.security.KeyStoreException
import java.security.KeyStoreSpi
import java.security.MessageDigest
import java.security.NoSuchProviderException
import java.security.cert.Certificate
import java.util.Collections
import java.util.Date
import java.util.Enumeration
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AndroidKeyStoreIdentityStoreRobolectricTest {

    private fun testMasterAeadProvider(seed: Long): MasterKeyAeadProvider {
        val masterKey = DeterministicSecurityRandom(seed).nextBytes(32)
        val aead = AesGcmJce(masterKey)
        return MasterKeyAeadProvider { aead }
    }

    @Test
    fun ed25519Identity_persistsEncryptedAtRest_reloadsIdenticalPeerIdAndVerifiesSignatures() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsName = "test_jambazi_id_store_1"
        val provider = testMasterAeadProvider(9001L)

        val store1 = AndroidKeyStoreIdentityStore(
            context = context,
            prefsName = prefsName,
            masterAeadProvider = provider
        )
        assertFalse(store1.hasIdentity("primary"))

        val created = store1.getOrCreateIdentity("primary", IdentityKeyAlgorithm.ED25519)
        assertTrue(store1.hasIdentity("primary"))
        val payload = "امضای هویت دستگاه جمع‌بازی".toByteArray(Charsets.UTF_8)
        val sig1 = created.sign(payload)
        assertTrue(IdentitySignatureVerifier.verify(created.publicIdentity, payload, sig1))

        // Inspect raw SharedPreferences on disk: MUST contain wrapped ciphertext (> 32B seed due to 12B IV + 16B GCM tag)
        // and MUST NOT store any plaintext private key
        val rawPrefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val wrappedB64 = requireNotNull(rawPrefs.getString("id_wrapped_seed_primary", null))
        val wrappedBytes = Base64.decode(wrappedB64, Base64.NO_WRAP)
        assertTrue("Wrapped seed must include AEAD IV + GCM tag (>= 60 bytes)", wrappedBytes.size >= 60)

        // Simulate app restart with a brand-new AndroidKeyStoreIdentityStore instance
        val store2 = AndroidKeyStoreIdentityStore(
            context = context,
            prefsName = prefsName,
            masterAeadProvider = provider
        )
        val reloaded = requireNotNull(store2.loadIdentity("primary"))
        assertEquals(created.publicIdentity, reloaded.publicIdentity)
        assertEquals(created.publicIdentity.peerId, reloaded.publicIdentity.peerId)

        // Re-loaded handle produces valid Ed25519 signatures matching original public key
        val sig2 = reloaded.sign(payload)
        assertTrue(IdentitySignatureVerifier.verify(created.publicIdentity, payload, sig2))
        assertTrue(IdentitySignatureVerifier.verify(reloaded.publicIdentity, payload, sig1))

        // Delete removes persisted identity completely
        store2.deleteIdentity("primary")
        assertFalse(store2.hasIdentity("primary"))
        assertNull(store2.loadIdentity("primary"))
    }

    @Test
    fun tamperedWrappedSeedOnDisk_failsAeadAuthenticationCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsName = "test_jambazi_id_store_tamper"
        val provider = testMasterAeadProvider(9002L)

        val store = AndroidKeyStoreIdentityStore(
            context = context,
            prefsName = prefsName,
            masterAeadProvider = provider
        )
        assertNotNull(store.getOrCreateIdentity("device", IdentityKeyAlgorithm.ED25519))

        // Flip 1 bit in stored wrapped seed ciphertext
        val rawPrefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val wrappedB64 = requireNotNull(rawPrefs.getString("id_wrapped_seed_device", null))
        val tampered = Base64.decode(wrappedB64, Base64.NO_WRAP).also {
            it[it.lastIndex] = (it[it.lastIndex].toInt() xor 0x01).toByte()
        }
        rawPrefs.edit()
            .putString("id_wrapped_seed_device", Base64.encodeToString(tampered, Base64.NO_WRAP))
            .commit()

        val reloadedStore = AndroidKeyStoreIdentityStore(
            context = context,
            prefsName = prefsName,
            masterAeadProvider = provider
        )
        try {
            reloadedStore.loadIdentity("device")
            fail("Expected GeneralSecurityException when wrapped seed ciphertext is tampered")
        } catch (_: GeneralSecurityException) {
            // Expected AEAD tag failure
        }
    }

    @Test
    fun wrappedEd25519AadBinding_rejectsCrossAliasCiphertextSwapAndEnforcesAlgorithmGuard() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsName = "test_jambazi_id_store_aad"
        val provider = testMasterAeadProvider(9003L)

        val store = AndroidKeyStoreIdentityStore(
            context = context,
            prefsName = prefsName,
            masterAeadProvider = provider
        )
        val alice = store.getOrCreateIdentity("alice", IdentityKeyAlgorithm.ED25519)
        val aliceAgain = store.getOrCreateIdentity("alice", IdentityKeyAlgorithm.ED25519)
        assertEquals("getOrCreateIdentity must be idempotent without key rotation", alice.publicIdentity, aliceAgain.publicIdentity)

        // Requesting a different algorithm on an existing alias MUST fail closed
        try {
            store.getOrCreateIdentity("alice", IdentityKeyAlgorithm.ECDSA_P256)
            fail("Expected IllegalArgumentException on algorithm mismatch for existing alias")
        } catch (_: IllegalArgumentException) {
            // Expected
        }

        // Copy alice's wrapped ciphertext & public key under alias "bob" -> AAD binds alias, so unwrap MUST fail!
        val rawPrefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val aliceWrapped = requireNotNull(rawPrefs.getString("id_wrapped_seed_alice", null))
        val alicePub = requireNotNull(rawPrefs.getString("id_pub_alice", null))
        rawPrefs.edit()
            .putString("id_alg_bob", IdentityKeyAlgorithm.ED25519.name)
            .putString("id_wrapped_seed_bob", aliceWrapped)
            .putString("id_pub_bob", alicePub)
            .commit()

        try {
            store.loadIdentity("bob")
            fail("Expected GeneralSecurityException when wrapped seed is transplanted to a different alias")
        } catch (_: GeneralSecurityException) {
            // Expected AEAD AAD mismatch
        }
    }

    @Test
    fun concurrentGetOrCreateIdentityAndHpkeKeyPair_returnIdenticalKeypairsWithoutRace() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsName = "test_jambazi_id_store_concurrent"
        val provider = testMasterAeadProvider(9004L)
        val store = AndroidKeyStoreIdentityStore(
            context = context,
            prefsName = prefsName,
            masterAeadProvider = provider
        )

        val workerCount = 16
        val pool = Executors.newFixedThreadPool(8)
        val startGate = CountDownLatch(1)
        try {
            val identityFutures = (0 until workerCount).map {
                pool.submit(
                    Callable {
                        startGate.await(5, TimeUnit.SECONDS)
                        store.getOrCreateIdentity("parallel_id", IdentityKeyAlgorithm.ED25519).publicIdentity
                    }
                )
            }
            val hpkeFutures = (0 until workerCount).map {
                pool.submit(
                    Callable {
                        startGate.await(5, TimeUnit.SECONDS)
                        store.getOrCreateHpkeKeyPair("parallel_hpke").exportPublicKeysetBytes()
                    }
                )
            }
            startGate.countDown()

            val identities = identityFutures.map { it.get(15, TimeUnit.SECONDS) }
            val hpkePubKeys = hpkeFutures.map { it.get(15, TimeUnit.SECONDS) }

            val expectedIdentity = requireNotNull(store.loadIdentity("parallel_id")).publicIdentity
            val expectedHpkePub = requireNotNull(store.loadHpkeKeyPair("parallel_hpke")).exportPublicKeysetBytes()

            identities.forEach { actual ->
                assertEquals(
                    "Concurrent getOrCreateIdentity calls must return identical PeerPublicIdentity",
                    expectedIdentity,
                    actual
                )
            }
            hpkePubKeys.forEach { actualBytes ->
                assertTrue(
                    "Concurrent getOrCreateHpkeKeyPair calls must return identical HPKE public keyset",
                    MessageDigest.isEqual(expectedHpkePub, actualBytes)
                )
            }
        } finally {
            pool.shutdownNow()
        }
    }

    @Test
    fun deleteIdentity_flushesSynchronouslyToFreshInstanceAndAllowsFreshRecreation() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsName = "test_jambazi_id_store_sync_delete_id"
        val provider = testMasterAeadProvider(9005L)

        val store1 = AndroidKeyStoreIdentityStore(
            context = context,
            prefsName = prefsName,
            masterAeadProvider = provider
        )
        val first = store1.getOrCreateIdentity("sync_alias", IdentityKeyAlgorithm.ED25519)
        assertTrue(store1.hasIdentity("sync_alias"))

        store1.deleteIdentity("sync_alias")

        // Verify a brand-new instance immediately sees the deletion (no stale metadata).
        val storeAfterDelete = AndroidKeyStoreIdentityStore(
            context = context,
            prefsName = prefsName,
            masterAeadProvider = provider
        )
        assertFalse(storeAfterDelete.hasIdentity("sync_alias"))
        assertNull(storeAfterDelete.loadIdentity("sync_alias"))
        val rawPrefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        assertNull(rawPrefs.getString("id_alg_sync_alias", null))
        assertNull(rawPrefs.getString("id_wrapped_seed_sync_alias", null))
        assertNull(rawPrefs.getString("id_pub_sync_alias", null))

        // Recreate under the same alias and confirm fresh metadata persists cleanly.
        val recreated = storeAfterDelete.getOrCreateIdentity("sync_alias", IdentityKeyAlgorithm.ED25519)
        assertTrue(storeAfterDelete.hasIdentity("sync_alias"))
        val storeAfterRecreate = AndroidKeyStoreIdentityStore(
            context = context,
            prefsName = prefsName,
            masterAeadProvider = provider
        )
        val reloaded = requireNotNull(storeAfterRecreate.loadIdentity("sync_alias"))
        assertEquals(recreated.publicIdentity, reloaded.publicIdentity)
        assertFalse(
            "Recreated identity must generate fresh key material",
            MessageDigest.isEqual(first.publicIdentity.publicKeyBytes, reloaded.publicIdentity.publicKeyBytes)
        )
    }

    @Test
    fun deleteHpkeKeyPair_flushesSynchronouslyToFreshInstanceAndAllowsFreshRecreation() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsName = "test_jambazi_id_store_sync_delete_hpke"
        val provider = testMasterAeadProvider(9006L)

        val store1 = AndroidKeyStoreIdentityStore(
            context = context,
            prefsName = prefsName,
            masterAeadProvider = provider
        )
        val firstPub = store1.getOrCreateHpkeKeyPair("sync_hpke").exportPublicKeysetBytes()
        assertNotNull(store1.loadHpkeKeyPair("sync_hpke"))

        store1.deleteHpkeKeyPair("sync_hpke")

        val storeAfterDelete = AndroidKeyStoreIdentityStore(
            context = context,
            prefsName = prefsName,
            masterAeadProvider = provider
        )
        assertNull(storeAfterDelete.loadHpkeKeyPair("sync_hpke"))
        val rawPrefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        assertNull(rawPrefs.getString("hpke_wrapped_sync_hpke", null))
        assertNull(rawPrefs.getString("hpke_pub_sync_hpke", null))

        val recreatedPub = storeAfterDelete.getOrCreateHpkeKeyPair("sync_hpke").exportPublicKeysetBytes()
        val storeAfterRecreate = AndroidKeyStoreIdentityStore(
            context = context,
            prefsName = prefsName,
            masterAeadProvider = provider
        )
        val reloadedPub = requireNotNull(storeAfterRecreate.loadHpkeKeyPair("sync_hpke")).exportPublicKeysetBytes()
        assertTrue(MessageDigest.isEqual(recreatedPub, reloadedPub))
        assertFalse(
            "Recreated HPKE keypair must generate fresh key material",
            MessageDigest.isEqual(firstPub, reloadedPub)
        )
    }

    @Test
    fun deleteIdentity_whenProviderUnavailable_reportsUnavailableAndClearsMetadataOnFreshInstance() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsName = "test_jambazi_id_store_provider_unavailable"
        val provider = testMasterAeadProvider(9007L)
        val unavailableKs = AndroidKeyStoreProvider {
            throw KeyStoreException("AndroidKeyStore not found", NoSuchProviderException("AndroidKeyStore"))
        }

        val store1 = AndroidKeyStoreIdentityStore(
            context = context,
            prefsName = prefsName,
            masterAeadProvider = provider,
            keyStoreProvider = unavailableKs
        )
        store1.getOrCreateIdentity("headless_alias", IdentityKeyAlgorithm.ED25519)
        assertTrue(store1.hasIdentity("headless_alias"))

        val result = store1.deleteIdentityWithResult("headless_alias")
        assertTrue(
            "Expected MetadataDeletedKeyStoreUnavailable, got $result",
            result is KeyDeletionResult.MetadataDeletedKeyStoreUnavailable
        )

        val freshStore = AndroidKeyStoreIdentityStore(
            context = context,
            prefsName = prefsName,
            masterAeadProvider = provider,
            keyStoreProvider = unavailableKs
        )
        assertFalse(freshStore.hasIdentity("headless_alias"))
        assertNull(freshStore.loadIdentity("headless_alias"))
        // Unit-returning override still completes cleanly when provider is genuinely missing.
        freshStore.deleteIdentity("headless_alias")
    }

    @Test
    fun deleteIdentity_whenHardwareDeleteThrowsOrLeavesOrphanAlias_failsExplicitlyInsteadOfSilentSuccess() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsName = "test_jambazi_id_store_delete_failure"
        val provider = testMasterAeadProvider(9008L)
        val ksAlias = "jambazi_id_ecdsa_orphan_alias"

        // Case 1: deleteEntry throws KeyStoreException and alias remains present
        val throwingAliases = mutableSetOf(ksAlias)
        val throwingKeyStore = createFakeKeyStore(
            aliases = throwingAliases,
            deleteBehavior = { throw KeyStoreException("TEE rejected delete") }
        )
        val throwingStore = AndroidKeyStoreIdentityStore(
            context = context,
            prefsName = prefsName,
            masterAeadProvider = provider,
            keyStoreProvider = AndroidKeyStoreProvider { throwingKeyStore }
        )
        throwingStore.getOrCreateIdentity("orphan_alias", IdentityKeyAlgorithm.ED25519)
        val throwResult = throwingStore.deleteIdentityWithResult("orphan_alias")
        assertTrue("Expected HardwareDeleteFailed, got $throwResult", throwResult is KeyDeletionResult.HardwareDeleteFailed)
        val throwFailure = throwResult as KeyDeletionResult.HardwareDeleteFailed
        assertTrue(throwFailure.aliasStillPresent)
        assertEquals(ksAlias, throwFailure.keystoreAlias)
        assertNotNull(throwFailure.cause)

        // Legacy Unit-returning deleteIdentity() must also throw instead of reporting silent success
        try {
            throwingStore.deleteIdentity("orphan_alias")
            fail("Expected IllegalStateException when AndroidKeyStore deleteEntry fails")
        } catch (_: IllegalStateException) {
            // Expected
        }

        // Case 2: deleteEntry returns normally WITHOUT removing alias (silent orphan alias)
        val silentOrphanAliases = mutableSetOf(ksAlias)
        val silentOrphanKeyStore = createFakeKeyStore(
            aliases = silentOrphanAliases,
            deleteBehavior = { /* no-op leaving orphan alias behind */ }
        )
        val silentOrphanStore = AndroidKeyStoreIdentityStore(
            context = context,
            prefsName = "${prefsName}_silent",
            masterAeadProvider = provider,
            keyStoreProvider = AndroidKeyStoreProvider { silentOrphanKeyStore }
        )
        val orphanResult = silentOrphanStore.deleteIdentityWithResult("orphan_alias")
        assertTrue("Expected HardwareDeleteFailed for silent orphan alias, got $orphanResult", orphanResult is KeyDeletionResult.HardwareDeleteFailed)
        assertTrue((orphanResult as KeyDeletionResult.HardwareDeleteFailed).aliasStillPresent)
        assertNull(orphanResult.cause)
        assertTrue("Orphan alias must remain observable via hasIdentity", silentOrphanStore.hasIdentity("orphan_alias"))
    }

    @Test
    fun deleteIdentity_whenHardwareAliasDeletedCleanly_reportsRemovedAndIsCleanOnNewInstance() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsName = "test_jambazi_id_store_hw_clean_delete"
        val provider = testMasterAeadProvider(9009L)
        val aliases = mutableSetOf("jambazi_id_ecdsa_hw_alias")
        val fakeKeyStore = createFakeKeyStore(
            aliases = aliases,
            deleteBehavior = { alias -> aliases.remove(alias) }
        )

        val store1 = AndroidKeyStoreIdentityStore(
            context = context,
            prefsName = prefsName,
            masterAeadProvider = provider,
            keyStoreProvider = AndroidKeyStoreProvider { fakeKeyStore }
        )
        store1.getOrCreateIdentity("hw_alias", IdentityKeyAlgorithm.ED25519)
        assertTrue(store1.hasIdentity("hw_alias"))

        val result = store1.deleteIdentityWithResult("hw_alias")
        assertEquals(
            KeyDeletionResult.Deleted(alias = "hw_alias", hardwareEntryRemoved = true),
            result
        )
        assertTrue(aliases.isEmpty())

        val store2 = AndroidKeyStoreIdentityStore(
            context = context,
            prefsName = prefsName,
            masterAeadProvider = provider,
            keyStoreProvider = AndroidKeyStoreProvider { fakeKeyStore }
        )
        assertFalse(store2.hasIdentity("hw_alias"))
        assertNull(store2.loadIdentity("hw_alias"))
    }

    @Test
    fun offMainSuspendHelpers_runBlockingKeyStoreCallsOnIoDispatcher() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsName = "test_jambazi_id_store_off_main"
        val provider = testMasterAeadProvider(9010L)
        val callerThread = Thread.currentThread().name
        val ksThreadRef = AtomicReference<String?>(null)
        val aliases = mutableSetOf("jambazi_id_ecdsa_io_alias")
        val ioExecutor = Executors.newSingleThreadExecutor { r -> Thread(r, "jambazi-test-io-thread") }
        try {
            val fakeKeyStore = createFakeKeyStore(
                aliases = aliases,
                deleteBehavior = { alias ->
                    ksThreadRef.set(Thread.currentThread().name)
                    aliases.remove(alias)
                }
            )
            val store = AndroidKeyStoreIdentityStore(
                context = context,
                prefsName = prefsName,
                masterAeadProvider = provider,
                keyStoreProvider = AndroidKeyStoreProvider { fakeKeyStore },
                ioDispatcher = ioExecutor.asCoroutineDispatcher()
            )
            store.getOrCreateIdentityOffMain("io_alias", IdentityKeyAlgorithm.ED25519)
            store.getOrCreateHpkeKeyPairOffMain("io_hpke")

            val idDelete = store.deleteIdentityOffMain("io_alias")
            assertEquals(KeyDeletionResult.Deleted(alias = "io_alias", hardwareEntryRemoved = true), idDelete)
            assertTrue(
                "Expected KeyStore call on jambazi-test-io-thread, got ${ksThreadRef.get()}",
                ksThreadRef.get()?.startsWith("jambazi-test-io-thread") == true
            )
            assertFalse(ksThreadRef.get() == callerThread)

            val hpkeDelete = store.deleteHpkeKeyPairOffMain("io_hpke")
            assertEquals(KeyDeletionResult.Deleted(alias = "io_hpke", hardwareEntryRemoved = false), hpkeDelete)
            assertFalse(store.hasIdentityOffMain("io_alias"))
            assertNull(store.loadHpkeKeyPairOffMain("io_hpke"))
        } finally {
            ioExecutor.shutdownNow()
        }
    }

    private fun createFakeKeyStore(
        aliases: MutableSet<String>,
        deleteBehavior: (String) -> Unit
    ): KeyStore {
        val spi = object : KeyStoreSpi() {
            override fun engineGetKey(alias: String?, password: CharArray?): Key? = null
            override fun engineGetCertificateChain(alias: String?): Array<Certificate>? = null
            override fun engineGetCertificate(alias: String?): Certificate? = null
            override fun engineGetCreationDate(alias: String?): Date? = null
            override fun engineSetKeyEntry(alias: String?, key: Key?, password: CharArray?, chain: Array<Certificate>?) = Unit
            override fun engineSetKeyEntry(alias: String?, key: ByteArray?, chain: Array<Certificate>?) = Unit
            override fun engineSetCertificateEntry(alias: String?, cert: Certificate?) = Unit
            override fun engineDeleteEntry(alias: String?) {
                if (alias != null) deleteBehavior(alias)
            }
            override fun engineAliases(): Enumeration<String> = Collections.enumeration(aliases.toList())
            override fun engineContainsAlias(alias: String?): Boolean = alias != null && alias in aliases
            override fun engineSize(): Int = aliases.size
            override fun engineIsKeyEntry(alias: String?): Boolean = alias != null && alias in aliases
            override fun engineIsCertificateEntry(alias: String?): Boolean = false
            override fun engineGetCertificateAlias(cert: Certificate?): String? = null
            override fun engineStore(stream: OutputStream?, password: CharArray?) = Unit
            override fun engineLoad(stream: InputStream?, password: CharArray?) = Unit
        }
        return object : KeyStore(spi, null, "AndroidKeyStore") {}.apply { load(null) }
    }
}
