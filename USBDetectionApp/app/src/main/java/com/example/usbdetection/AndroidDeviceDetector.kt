package com.example.usbdetection

import android.hardware.usb.UsbDevice

/**
 * Utility class for detecting and analyzing Android devices
 * Helps identify device types and extract useful information
 */
class AndroidDeviceDetector {
    
    /**
     * Checks if a USB device is an Android device based on vendor ID
     */
    fun isAndroidDevice(device: UsbDevice): Boolean {
        return device.vendorId in UsbConstants.ANDROID_VENDOR_IDS
    }
    
    /**
     * Gets the manufacturer name based on vendor ID
     */
    fun getManufacturerName(vendorId: Int): String {
        return when (vendorId) {
            0x18D1 -> "Google"
            0x04E8 -> "Samsung"
            0x22B8 -> "Motorola"
            0x0BB4 -> "HTC"
            0x12D1 -> "Huawei"
            0x1004 -> "LG"
            0x05C6 -> "Qualcomm"
            0x2717 -> "Xiaomi"
            0x2A45 -> "OnePlus"
            0x19D2 -> "ZTE"
            else -> "Unknown"
        }
    }
    
    /**
     * Creates a comprehensive device information string
     */
    fun getDeviceInfo(device: UsbDevice, isConnected: Boolean): String {
        val isAndroid = isAndroidDevice(device)
        val manufacturer = getManufacturerName(device.vendorId)
        
        return buildString {
            appendLine("Device Name: ${device.deviceName}")
            appendLine("Manufacturer: $manufacturer")
            appendLine("Vendor ID: 0x${device.vendorId.toString(16).uppercase()}")
            appendLine("Product ID: 0x${device.productId.toString(16).uppercase()}")
            appendLine("Device Class: ${device.deviceClass}")
            appendLine("Interface Count: ${device.interfaceCount}")
            appendLine("Type: ${if (isAndroid) "Android Device" else "USB Device"}")
            append("Connection Status: ${if (isConnected) "Connected" else "Disconnected"}")
        }
    }
    
    /**
     * Gets a short device identifier for display
     */
    fun getDeviceDisplayName(device: UsbDevice): String {
        val manufacturer = getManufacturerName(device.vendorId)
        return if (manufacturer != "Unknown") {
            "$manufacturer Device (${device.deviceName})"
        } else {
            device.deviceName ?: "Unknown USB Device"
        }
    }
    
    /**
     * Checks if device supports ADB (Android Debug Bridge)
     * ADB typically uses class 255 (vendor specific)
     */
    fun supportsAdb(device: UsbDevice): Boolean {
        return isAndroidDevice(device) && device.deviceClass == 255
    }
}