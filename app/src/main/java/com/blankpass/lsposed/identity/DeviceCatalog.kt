package com.blankpass.lsposed.identity

/**
 * A deliberately small, curated catalog. The generator only chooses a device whose available
 * Android version is not newer than the real device, avoiding impossible SDK_INT values.
 */
object DeviceCatalog {
    private fun v(release: String, sdk: Int, patch: String, build: String, incremental: String, display: String = build) =
        OsVariant(release, sdk, patch, build, incremental, display)

    private fun t(
        id: String,
        manufacturer: String,
        brand: String,
        model: String,
        device: String,
        product: String,
        board: String,
        hardware: String,
        bootloader: String,
        radio: String,
        host: String,
        user: String,
        imeiPrefix: String,
        serialPrefix: String,
        variants: List<OsVariant>
    ) = VirtualDeviceTemplate(
        id, manufacturer, brand, model, device, product, board, hardware, bootloader, radio,
        host, user, "release-keys", "user", imeiPrefix, serialPrefix, variants
    )

    val templates: List<VirtualDeviceTemplate> = listOf(
        t("xiaomi-14", "Xiaomi", "Xiaomi", "23127PN0CC", "houji", "houji", "houji", "qcom", "unknown", "unknown", "builder", "builder", "86592103", "XM", listOf(
            v("14", 34, "2025-04-01", "UKQ1.231003.002", "V816.0.8.0.UNCCNXM"),
            v("15", 35, "2025-06-01", "AP3A.240905.015.A2", "OS2.0.8.0.VNCCNXM")
        )),
        t("redmi-k70-pro", "Xiaomi", "Redmi", "23117RK66C", "manet", "manet", "manet", "qcom", "unknown", "unknown", "builder", "builder", "86789204", "RD", listOf(
            v("14", 34, "2025-02-01", "UKQ1.231003.002", "V816.0.7.0.UNKCNXM"),
            v("15", 35, "2025-05-01", "AP3A.240905.015.A2", "OS2.0.6.0.VNKCNXM")
        )),
        t("xiaomi-13", "Xiaomi", "Xiaomi", "2211133C", "fuxi", "fuxi", "fuxi", "qcom", "unknown", "unknown", "builder", "builder", "86018403", "XF", listOf(
            v("13", 33, "2024-04-01", "TKQ1.220829.002", "V816.0.4.0.UMCCNXM"),
            v("14", 34, "2025-01-01", "UKQ1.231003.002", "V816.0.6.0.UMCCNXM")
        )),
        t("oneplus-12", "OnePlus", "OnePlus", "CPH2581", "waffle", "waffle", "kalama", "qcom", "unknown", "unknown", "abfarm", "builder", "86920304", "OP", listOf(
            v("14", 34, "2025-01-01", "UKQ1.230924.001", "CPH2581_14.0.0.602(EX01)"),
            v("15", 35, "2025-05-01", "AP3A.240905.015.A2", "CPH2581_15.0.0.301(EX01)")
        )),
        t("pixel-8-pro", "Google", "google", "Pixel 8 Pro", "husky", "husky", "husky", "husky", "ripcurrent", "g5300g-240430-240508-b-11846469", "abfarm", "android-build", "35742109", "GP", listOf(
            v("14", 34, "2025-01-05", "AP1A.240505.004", "11622364"),
            v("15", 35, "2025-06-05", "AP3A.241105.007", "12456789")
        )),
        t("samsung-s24-ultra", "samsung", "samsung", "SM-S9280", "e3q", "e3qzcx", "e3q", "qcom", "S9280ZCS2AXK1", "S9280ZCS2AXK1", "21DKF", "dpi", "35693803", "SM", listOf(
            v("14", 34, "2025-02-01", "UP1A.231005.007", "S9280ZCS2AXK1"),
            v("15", 35, "2025-06-01", "AP3A.240905.015.A2", "S9280ZCS3BYD1")
        )),
        t("oppo-find-x7", "OPPO", "OPPO", "PHZ110", "PHZ110", "PHZ110", "kalama", "qcom", "unknown", "unknown", "abfarm", "builder", "86864305", "FK", listOf(
            v("14", 34, "2025-01-01", "UKQ1.230924.001", "PHZ110_14.0.0.510(CN01)")
        )),
        t("vivo-x100-pro", "vivo", "vivo", "V2309A", "PD2309", "PD2309", "kalama", "qcom", "unknown", "unknown", "abfarm", "builder", "86922704", "VX", listOf(
            v("14", 34, "2025-03-01", "UKQ1.230924.001", "PD2309_A_14.0.18.5.W10")
        )),
        t("honor-magic6-pro", "HONOR", "HONOR", "BVL-AN16", "BVL", "BVL-AN16", "taro", "qcom", "unknown", "unknown", "abfarm", "builder", "86671504", "HN", listOf(
            v("14", 34, "2025-02-01", "UKQ1.230924.001", "8.0.0.156(CN01)")
        )),
        t("redmi-note-13-pro-plus", "Xiaomi", "Redmi", "23090RA98C", "zircon", "zircon", "zircon", "mt6895", "unknown", "unknown", "builder", "builder", "86133205", "RN", listOf(
            v("13", 33, "2024-05-01", "TKQ1.220829.002", "V816.0.3.0.TMPCNXM"),
            v("14", 34, "2025-01-01", "UKQ1.231003.002", "V816.0.5.0.UMOCNXM")
        )),
        t("pixel-4", "Google", "google", "Pixel 4", "flame", "flame", "flame", "flame", "flame-0.3-7623191", "g8150-00102-210507-b-7336570", "abfarm", "android-build", "35487904", "P4", listOf(
            v("10", 29, "2021-10-05", "QP1A.190711.020", "7474174"),
            v("11", 30, "2022-07-05", "RP1A.200720.009", "8008407")
        )),
        t("redmi-k30-pro", "Xiaomi", "Redmi", "M2001J11C", "lmi", "lmi", "lmi", "qcom", "unknown", "unknown", "builder", "builder", "86219303", "K3", listOf(
            v("10", 29, "2021-03-01", "QKQ1.191117.002", "V12.5.3.0.RJKCNXM"),
            v("11", 30, "2022-01-01", "RKQ1.200826.002", "V12.5.8.0.RJKCNXM")
        )),
        t("mi-6", "Xiaomi", "Xiaomi", "MCE16", "sagit", "sagit", "msm8998", "qcom", "unknown", "unknown", "builder", "builder", "86188203", "M6", listOf(
            v("8.0.0", 26, "2018-07-01", "OPR1.170623.032", "V10.0.1.0.OCACNFH"),
            v("9", 28, "2019-10-01", "PKQ1.181203.001", "V11.0.2.0.PCACNXM")
        )),
        t("oneplus-5t", "OnePlus", "OnePlus", "ONEPLUS A5010", "dumpling", "dumpling", "msm8998", "qcom", "unknown", "unknown", "abfarm", "builder", "86477603", "5T", listOf(
            v("8.0.0", 26, "2018-04-01", "OPR1.170623.032", "ONEPLUS A5010_43_180416"),
            v("9", 28, "2019-05-01", "PKQ1.180716.001", "ONEPLUS A5010_43_190516")
        )),
        t("galaxy-s8", "samsung", "samsung", "SM-G9500", "dreamqltezc", "dreamqltezc", "msm8998", "qcom", "G9500ZHS5CSG1", "G9500ZHS5CSG1", "SWDD5512", "dpi", "35722908", "G8", listOf(
            v("8.0.0", 26, "2018-06-01", "R16NW", "G9500ZHS2CRF1"),
            v("9", 28, "2019-08-01", "PPR1.180610.011", "G9500ZHS5CSG1")
        ))
    )

    fun eligible(actualSdk: Int): List<Pair<VirtualDeviceTemplate, List<OsVariant>>> =
        templates.mapNotNull { template ->
            val variants = template.osVariants.filter { it.sdkInt <= actualSdk }
            if (variants.isEmpty()) null else template to variants
        }
}