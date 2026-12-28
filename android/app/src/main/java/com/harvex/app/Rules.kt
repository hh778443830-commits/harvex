package com.harvex.app

enum class AccountType(val label: String) {
    ASSET("أصول"), LIABILITY("خصوم"), EQUITY("حقوق ملكية"), REVENUE("إيرادات"), EXPENSE("مصروفات")
}

val ACTIVITIES = listOf("بقالة وسوبرماركت", "ملابس وأحذية", "أثاث ومفروشات", "مطعم وكافيه",
    "إلكترونيات وجوالات", "جملة وتجزئة", "مستودعات ومخازن", "شركة أو مؤسسة", "أدوات منزلية", "نشاط آخر")

val CURRENCIES = listOf("ريال يمني", "ريال سعودي", "دولار أمريكي")

/** يحول الأرقام العربية إلى لاتينية */
fun latinDigits(s: String): String = s.map {
    when (it) { in '٠'..'٩' -> '0' + (it - '٠'); '٫' -> '.'; else -> it }
}.joinToString("")

/** نسبة بين 0 و100، والفارغ يعني صفراً، وnull يعني قيمة غير صالحة */
fun parsePercent(s: String): Double? =
    if (s.isBlank()) 0.0 else latinDigits(s.trim()).toDoubleOrNull()?.takeIf { it in 0.0..100.0 }

val DEFAULT_ACCOUNTS: List<Triple<String, String, AccountType>> = listOf(
    Triple("1100", "الصندوق", AccountType.ASSET),
    Triple("1200", "البنك", AccountType.ASSET),
    Triple("1300", "العملاء", AccountType.ASSET),
    Triple("1400", "المخزون", AccountType.ASSET),
    Triple("2100", "الموردون", AccountType.LIABILITY),
    Triple("2200", "الضرائب المستحقة", AccountType.LIABILITY),
    Triple("3100", "رأس المال", AccountType.EQUITY),
    Triple("3200", "الأرباح المحتجزة", AccountType.EQUITY),
    Triple("4100", "المبيعات", AccountType.REVENUE),
    Triple("4200", "إيرادات أخرى", AccountType.REVENUE),
    Triple("5100", "تكلفة البضاعة المباعة", AccountType.EXPENSE),
    Triple("5200", "المصروفات العمومية", AccountType.EXPENSE),
)
