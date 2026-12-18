package com.watchbridge.ble

import android.app.Application
import android.bluetooth.BluetoothManager
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class PhoneNameTest {

    private val context = RuntimeEnvironment.getApplication()
    private val bonds = BondManager(context)

    private fun pair(bluetoothName: String?) {
        val adapter = context.getSystemService(BluetoothManager::class.java).adapter
        shadowOf(adapter).setEnabled(true)
        val device = adapter.getRemoteDevice("00:11:22:33:44:55")
        shadowOf(device).setName(bluetoothName)
        shadowOf(adapter).setBondedDevices(setOf(device))
        bonds.rememberConnectedPhone(device)
    }

    @Test
    fun usesTheNameOnTheWatchsBluetooth() {
        pair("iPhone de Ana")
        assertEquals("iPhone de Ana", bonds.phoneName("Otro"))
    }

    @Test
    fun withoutABluetoothNameUsesWhatThePhoneCallsItself() {
        pair(" ")
        assertEquals("iPhone de Ana", bonds.phoneName("iPhone de Ana"))
    }

    @Test
    fun withoutAnyNameSaysIphone() {
        assertEquals("iPhone", bonds.phoneName(null))
    }
}