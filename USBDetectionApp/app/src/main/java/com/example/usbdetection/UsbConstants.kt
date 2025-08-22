package com.example.usbdetection

/**
 * Central location for all USB-related constants
 * Makes it easy to manage and update USB specifications
 */
object UsbConstants {
    
    // USB Permission Action
    const val ACTION_USB_PERMISSION = "com.example.usbdetection.USB_PERMISSION"
    
    // USB Endpoint Types - defines how data is transferred
    const val USB_ENDPOINT_XFER_CONTROL = 0     // Control transfers for device setup
    const val USB_ENDPOINT_XFER_ISOC = 1        // Isochronous transfers for real-time data
    const val USB_ENDPOINT_XFER_BULK = 2        // Bulk transfers for large data
    const val USB_ENDPOINT_XFER_INT = 3         // Interrupt transfers for small, frequent data
    
    // USB Endpoint Directions - data flow direction
    const val USB_DIR_OUT = 0x00  // Host to Device
    const val USB_DIR_IN = 0x80   // Device to Host
    
    // Communication settings
    const val COMMAND_TIMEOUT_MS = 5000  // 5 second timeout for commands
    
    // Android device vendor IDs - identifies different manufacturers
    val ANDROID_VENDOR_IDS = setOf(
        0x18D1, // Google (Pixel, Nexus devices)
        0x04E8, // Samsung
        0x22B8, // Motorola
        0x0BB4, // HTC
        0x12D1, // Huawei
        0x1004, // LG
        0x05C6, // Qualcomm
        0x2717, // Xiaomi
        0x2A45, // OnePlus
        0x19D2  // ZTE
    )
    
    /**
     * Converts USB endpoint type number to human-readable string
     */
    fun getEndpointTypeName(type: Int): String {
        return when (type) {
            USB_ENDPOINT_XFER_CONTROL -> "Control"
            USB_ENDPOINT_XFER_ISOC -> "Isochronous"
            USB_ENDPOINT_XFER_BULK -> "Bulk"
            USB_ENDPOINT_XFER_INT -> "Interrupt"
            else -> "Unknown"
        }
    }
    
    /**
     * Converts USB endpoint direction to human-readable string
     */
    fun getEndpointDirectionName(direction: Int): String {
        return when (direction) {
            USB_DIR_IN -> "IN"
            USB_DIR_OUT -> "OUT"
            else -> "Unknown"
        }
    }
}