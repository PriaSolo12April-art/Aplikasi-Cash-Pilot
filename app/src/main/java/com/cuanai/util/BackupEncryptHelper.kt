package com.cuanai.util

import android.content.Context
import java.io.File
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

object BackupEncryptHelper {
    private const val ALGORITHM = "AES/GCM/NoPadding"
    
    // Predefined 256-bit key for local database backup encryption
    private val KEY_BYTES = byteArrayOf(
        0x50, 0x6e, 0x67, 0x61, 0x6d, 0x61, 0x6e, 0x61, 
        0x6e, 0x43, 0x75, 0x61, 0x6e, 0x41, 0x49, 0x4b,
        0x65, 0x79, 0x32, 0x30, 0x32, 0x36, 0x4c, 0x6f, 
        0x63, 0x61, 0x6c, 0x45, 0x6e, 0x63, 0x72, 0x79
    )

    fun encrypt(data: ByteArray): ByteArray {
        val secretKey = SecretKeySpec(KEY_BYTES, "AES")
        val cipher = Cipher.getInstance(ALGORITHM)
        val iv = ByteArray(12)
        SecureRandom().nextBytes(iv)
        val spec = GCMParameterSpec(128, iv)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, spec)
        val cipherText = cipher.doFinal(data)
        
        // Output format: IV (12 bytes) + CipherText
        return iv + cipherText
    }

    fun decrypt(encryptedData: ByteArray): ByteArray {
        if (encryptedData.size < 12) throw IllegalArgumentException("Data backup tidak valid atau rusak")
        val secretKey = SecretKeySpec(KEY_BYTES, "AES")
        val cipher = Cipher.getInstance(ALGORITHM)
        val iv = encryptedData.sliceArray(0..11)
        val cipherText = encryptedData.sliceArray(12 until encryptedData.size)
        val spec = GCMParameterSpec(128, iv)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, spec)
        return cipher.doFinal(cipherText)
    }

    fun getDatabaseBytes(context: Context): ByteArray {
        val dbFile = context.getDatabasePath("cuan_database")
        if (!dbFile.exists()) return byteArrayOf()
        return dbFile.readBytes()
    }

    fun restoreDatabaseBytes(context: Context, dbBytes: ByteArray): Boolean {
        return try {
            val dbFile = context.getDatabasePath("cuan_database")
            
            // Delete active WAL and SHM journal files to prevent database corruption
            val walFile = File(dbFile.path + "-wal")
            val shmFile = File(dbFile.path + "-shm")
            if (walFile.exists()) walFile.delete()
            if (shmFile.exists()) shmFile.delete()
            
            dbFile.writeBytes(dbBytes)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
