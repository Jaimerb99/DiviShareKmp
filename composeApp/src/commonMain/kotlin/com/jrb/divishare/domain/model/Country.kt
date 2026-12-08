package com.jrb.divishare.domain.model

// A country as the phone prefix selector needs it: the display name comes from the platform, in the device language
data class Country(
    val isoCode: String,
    // Calling code without "+", for example "34"
    val dialCode: String
) {
    val dialPrefix: String get() = "+$dialCode"

    val flag: String get() = flagEmoji(isoCode)
}

// Flags are the two regional indicator symbols of the ISO code
fun flagEmoji(isoCode: String): String = isoCode.uppercase().map { regionalIndicator(it) }.joinToString("")

private const val EURO_FLAG_ISO = "EU"
private const val ISO_LENGTH = 2

/**
 * Flag of the country a currency belongs to: the first two letters of a currency code are the ISO code of its
 * country (USD, GBP, JPY), and the euro has the European flag. Currencies shared by several countries (XOF, XAF),
 * metals and the like have no flag.
 */
fun currencyFlagIso(currency: String): String? {
    val iso = currency.take(ISO_LENGTH).uppercase()
    val isKnown = iso == EURO_FLAG_ISO || AllCountries.any { it.isoCode == iso }
    return iso.takeIf { isKnown }
}

private const val REGIONAL_INDICATOR_A = 0x1F1E6
private const val SUPPLEMENTARY_BASE = 0x10000
private const val SURROGATE_SHIFT = 10
private const val SURROGATE_MASK = 0x3FF
private const val HIGH_SURROGATE_START = 0xD800
private const val LOW_SURROGATE_START = 0xDC00

private fun regionalIndicator(letter: Char): String {
    val offset = REGIONAL_INDICATOR_A + (letter - 'A') - SUPPLEMENTARY_BASE
    val high = (HIGH_SURROGATE_START + (offset shr SURROGATE_SHIFT)).toChar()
    val low = (LOW_SURROGATE_START + (offset and SURROGATE_MASK)).toChar()
    return "$high$low"
}

private const val RAW_COUNTRIES = "AD:376,AE:971,AF:93,AG:1,AI:1,AL:355,AM:374,AO:244,AR:54,AS:1,AT:43,AU:61,AW:297,AZ:994,BA:387,BB:1,BD:880,BE:32,BF:226,BG:359,BH:973,BI:257,BJ:229,BM:1,BN:673,BO:591,BR:55,BS:1,BT:975,BW:267,BY:375,BZ:501,CA:1,CD:243,CF:236,CG:242,CH:41,CI:225,CK:682,CL:56,CM:237,CN:86,CO:57,CR:506,CU:53,CV:238,CY:357,CZ:420,DE:49,DJ:253,DK:45,DM:1,DO:1,DZ:213,EC:593,EE:372,EG:20,ER:291,ES:34,ET:251,FI:358,FJ:679,FM:691,FO:298,FR:33,GA:241,GB:44,GD:1,GE:995,GH:233,GI:350,GL:299,GM:220,GN:224,GQ:240,GR:30,GT:502,GU:1,GW:245,GY:592,HK:852,HN:504,HR:385,HT:509,HU:36,ID:62,IE:353,IL:972,IN:91,IQ:964,IR:98,IS:354,IT:39,JM:1,JO:962,JP:81,KE:254,KG:996,KH:855,KI:686,KM:269,KN:1,KP:850,KR:82,KW:965,KY:1,KZ:7,LA:856,LB:961,LC:1,LI:423,LK:94,LR:231,LS:266,LT:370,LU:352,LV:371,LY:218,MA:212,MC:377,MD:373,ME:382,MG:261,MH:692,MK:389,ML:223,MM:95,MN:976,MO:853,MR:222,MS:1,MT:356,MU:230,MV:960,MW:265,MX:52,MY:60,MZ:258,NA:264,NC:687,NE:227,NG:234,NI:505,NL:31,NO:47,NP:977,NR:674,NZ:64,OM:968,PA:507,PE:51,PF:689,PG:675,PH:63,PK:92,PL:48,PR:1,PS:970,PT:351,PW:680,PY:595,QA:974,RO:40,RS:381,RU:7,RW:250,SA:966,SB:677,SC:248,SD:249,SE:46,SG:65,SI:386,SK:421,SL:232,SM:378,SN:221,SO:252,SR:597,SS:211,ST:239,SV:503,SY:963,SZ:268,TC:1,TD:235,TG:228,TH:66,TJ:992,TL:670,TM:993,TN:216,TO:676,TR:90,TT:1,TV:688,TW:886,TZ:255,UA:380,UG:256,US:1,UY:598,UZ:998,VA:379,VC:1,VE:58,VG:1,VI:1,VN:84,VU:678,WS:685,XK:383,YE:967,ZA:27,ZM:260,ZW:263"

val AllCountries: List<Country> = RAW_COUNTRIES.split(",").map {
    val (iso, dial) = it.split(":")
    Country(iso, dial)
}

private const val DEFAULT_COUNTRY_ISO = "ES"

fun countryOf(isoCode: String?): Country =
    AllCountries.firstOrNull { it.isoCode.equals(isoCode, ignoreCase = true) }
        ?: AllCountries.first { it.isoCode == DEFAULT_COUNTRY_ISO }

// Several countries share a calling code (+1, +7): the device country wins when it is one of them
fun countryForDialCode(dialCode: String, preferredIso: String?): Country? {
    val candidates = AllCountries.filter { it.dialCode == dialCode }
    return candidates.firstOrNull { it.isoCode.equals(preferredIso, ignoreCase = true) } ?: candidates.firstOrNull()
}
