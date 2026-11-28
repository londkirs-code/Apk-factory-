package com.londkirs.barcodia.model

import com.google.zxing.BarcodeFormat
import zxingcpp.BarcodeReader

enum class BarcodeCategory(val label: String, val explain: String) {
    MATRIX("דו־ממדי", "מטריצה של ריבועים או נקודות. מחזיק הרבה מידע, עמיד לנזק ונקרא מכל כיוון."),
    STACKED("מוערם", "כמה שורות של ברקוד קווי זו מעל זו. מחזיק יותר מידע מברקוד קווי רגיל."),
    LINEAR("קווי (חד־ממדי)", "פסים בעוביים שונים. פשוט, מהיר וזול להדפסה, אבל מחזיק מעט מידע — לרוב מספרים."),
}

/**
 * Catalog of every barcode symbology the app understands.
 * [writeFormat] is non-null when the app can also create (encode) the symbology.
 */
enum class BarcodeType(
    val title: String,
    val hebName: String,
    val category: BarcodeCategory,
    val writeFormat: BarcodeFormat?,
    val summary: String,
    val description: String,
    val capacity: String,
    val usage: String,
    val inputHint: String,
    val example: String,
) {
    QR_CODE(
        "QR Code", "קוד QR", BarcodeCategory.MATRIX, BarcodeFormat.QR_CODE,
        "הברקוד הנפוץ בעולם — קישורים, Wi‑Fi, אנשי קשר ועוד.",
        "קוד QR (Quick Response) הומצא ב־1994 ביפן. שלושת הריבועים הגדולים בפינות מאפשרים לסורק לזהות את הקוד מכל זווית. הקוד כולל תיקון שגיאות, כך שגם אם חלק ממנו מלוכלך או מכוסה — עדיין אפשר לקרוא אותו.",
        "עד 4,296 תווים אלפאנומריים, 7,089 ספרות או 2,953 בתים (כולל עברית ואימוג׳י).",
        "קישורים לאתרים, תפריטים במסעדות, התחברות לרשת Wi‑Fi, כרטיסי ביקור, תשלומים, כרטיסים לאירועים.",
        "כל טקסט — כולל עברית, קישורים ונתונים מובנים.",
        "https://example.com",
    ),
    MICRO_QR(
        "Micro QR", "מיקרו QR", BarcodeCategory.MATRIX, null,
        "גרסה זעירה של QR עם ריבוע זיהוי אחד בלבד.",
        "מיקרו QR נועד למקומות שבהם אין מקום לקוד QR רגיל, למשל על רכיבים אלקטרוניים קטנים. יש לו ריבוע זיהוי אחד בלבד ושוליים צרים יותר.",
        "עד 35 ספרות או 21 תווים.",
        "סימון רכיבים אלקטרוניים, חלקי מכונות ומוצרים קטנים מאוד.",
        "", "",
    ),
    RMQR(
        "rMQR", "QR מלבני (rMQR)", BarcodeCategory.MATRIX, null,
        "קוד QR מלבני וצר שמתאים לפסים דקים.",
        "rMQR (Rectangular Micro QR) הוא תקן חדש יחסית (2022) לקוד QR מלבני. הוא מתאים להדפסה על משטחים צרים וארוכים, כמו שולי אריזה או כבלים.",
        "עד 361 ספרות או 219 תווים.",
        "אריזות צרות, מבחנות במעבדה, כבלים ושלטים צרים.",
        "", "",
    ),
    AZTEC(
        "Aztec", "אצטק (Aztec)", BarcodeCategory.MATRIX, BarcodeFormat.AZTEC,
        "קוד ריבועי עם \"עין\" במרכז — נפוץ בכרטיסי טיסה ורכבת.",
        "קוד אצטק מזוהה לפי מטרת הריבועים שבמרכזו. הוא לא צריך שוליים לבנים סביבו, ולכן חוסך מקום ומתאים במיוחד למסכים של טלפונים.",
        "עד 3,067 תווים או 3,832 ספרות.",
        "כרטיסי עלייה למטוס, כרטיסי רכבת ותחבורה ציבורית, מסמכים רפואיים.",
        "כל טקסט — כולל עברית.",
        "BOARDING PASS TLV-JFK",
    ),
    DATA_MATRIX(
        "Data Matrix", "דאטה מטריקס", BarcodeCategory.MATRIX, BarcodeFormat.DATA_MATRIX,
        "ריבוע קטן ודחוס מאוד — לתעשייה, תרופות ודואר.",
        "דאטה מטריקס מזוהה לפי מסגרת בצורת L בשני צדדים ופס מנוקד בשני הצדדים האחרים. הוא דחוס מאוד ונקרא היטב גם כשהוא זעיר — לפעמים פחות מסנטימטר.",
        "עד 2,335 תווים או 3,116 ספרות.",
        "אריזות תרופות, רכיבים אלקטרוניים, חלקי רכב, בולי דואר.",
        "כל טקסט.",
        "SN-2026-000123",
    ),
    PDF_417(
        "PDF417", "PDF417", BarcodeCategory.STACKED, BarcodeFormat.PDF_417,
        "ברקוד מוערם ורחב — ברישיונות נהיגה ובכרטיסי טיסה.",
        "PDF417 בנוי מכמה שורות של פסים זו מעל זו. הוא מחזיק כמות גדולה של מידע ויכול לכלול תיקון שגיאות ברמה גבוהה.",
        "עד 1,850 תווים או 2,710 ספרות.",
        "רישיונות נהיגה, תעודות זהות, כרטיסי טיסה, מסמכי משלוח.",
        "כל טקסט.",
        "PDF417 DEMO",
    ),
    MAXICODE(
        "MaxiCode", "מקסיקוד", BarcodeCategory.MATRIX, null,
        "משושים סביב עיגול במרכז — של חברת UPS.",
        "מקסיקוד פותח על ידי UPS למיון חבילות מהיר על מסוע. הוא בנוי ממשושים קטנים סביב מטרה עגולה במרכז, ותמיד בגודל קבוע.",
        "עד 93 תווים.",
        "מיון ומעקב אחרי חבילות של UPS.",
        "", "",
    ),
    EAN_13(
        "EAN-13", "EAN‑13", BarcodeCategory.LINEAR, BarcodeFormat.EAN_13,
        "הברקוד שעל כמעט כל מוצר בסופר (13 ספרות).",
        "EAN‑13 הוא תקן המוצרים הבינלאומי. 3 הספרות הראשונות מציינות את הארגון המקומי של GS1 שהנפיק את הקוד (בישראל: 729), אחריהן קוד היצרן וקוד המוצר, והספרה האחרונה היא ספרת ביקורת שמחושבת אוטומטית.",
        "בדיוק 13 ספרות (12 + ספרת ביקורת).",
        "מוצרים בחנויות ובסופרמרקטים, ספרים (ISBN), עיתונים.",
        "12 ספרות — האפליקציה תחשב את ספרת הביקורת. אפשר גם להזין 13 ספרות.",
        "729000000001",
    ),
    EAN_8(
        "EAN-8", "EAN‑8", BarcodeCategory.LINEAR, BarcodeFormat.EAN_8,
        "גרסה קצרה של EAN למוצרים קטנים (8 ספרות).",
        "EAN‑8 משמש מוצרים קטנים מכדי להכיל EAN‑13, כמו מסטיקים או מוצרי קוסמטיקה.",
        "בדיוק 8 ספרות (7 + ספרת ביקורת).",
        "מוצרים קטנים.",
        "7 ספרות — ספרת הביקורת תחושב אוטומטית.",
        "1234567",
    ),
    UPC_A(
        "UPC-A", "UPC‑A", BarcodeCategory.LINEAR, BarcodeFormat.UPC_A,
        "ברקוד המוצרים של צפון אמריקה (12 ספרות).",
        "UPC‑A הוא התקן האמריקאי למוצרים בחנויות. הוא תואם ל־EAN‑13: כל UPC‑A הוא בעצם EAN‑13 שמתחיל ב־0.",
        "בדיוק 12 ספרות (11 + ספרת ביקורת).",
        "מוצרים בארה״ב ובקנדה.",
        "11 ספרות — ספרת הביקורת תחושב אוטומטית.",
        "03600029145",
    ),
    UPC_E(
        "UPC-E", "UPC‑E", BarcodeCategory.LINEAR, BarcodeFormat.UPC_E,
        "UPC מכווץ למוצרים קטנים (8 ספרות).",
        "UPC‑E הוא גרסה דחוסה של UPC‑A, שמוחקת אפסים כדי לחסוך מקום. הספרה הראשונה חייבת להיות 0 או 1.",
        "8 ספרות (מתחיל ב־0 או 1, כולל ספרת ביקורת).",
        "פחיות ומוצרים קטנים בצפון אמריקה.",
        "7 ספרות שמתחילות ב־0 או 1 — ספרת הביקורת תחושב אוטומטית.",
        "0123456",
    ),
    CODE_128(
        "Code 128", "קוד 128", BarcodeCategory.LINEAR, BarcodeFormat.CODE_128,
        "ברקוד קווי גמיש לכל תווי ה־ASCII — לוגיסטיקה ומשלוחים.",
        "קוד 128 יכול לקודד את כל תווי ה־ASCII (אותיות באנגלית, ספרות וסימנים). הוא דחוס במיוחד כשהתוכן מספרי, ולכן הוא הנפוץ ביותר בלוגיסטיקה.",
        "באורך משתנה. מעשית עד כ־80 תווים.",
        "תוויות משלוח, מחסנים, מעקב מלאי, כרטיסי ספרייה.",
        "אותיות באנגלית, ספרות וסימנים (ללא עברית).",
        "PKG-0042-IL",
    ),
    CODE_39(
        "Code 39", "קוד 39", BarcodeCategory.LINEAR, BarcodeFormat.CODE_39,
        "ברקוד קווי ותיק — אותיות גדולות, ספרות וכמה סימנים.",
        "קוד 39 הוא מהברקודים הוותיקים. כל תו בנוי מ־9 אלמנטים, ושלושה מהם רחבים — ומכאן השם. הוא פשוט להדפסה אבל תופס יותר מקום מקוד 128.",
        "באורך משתנה. תווים: A–Z, 0–9, רווח ו־ - . \$ / + %",
        "תעשייה, צבא, תגי עובדים, בתי חולים.",
        "אותיות גדולות באנגלית, ספרות והסימנים ‎- . \$ / + %‎ ורווח.",
        "CODE-39",
    ),
    CODE_93(
        "Code 93", "קוד 93", BarcodeCategory.LINEAR, BarcodeFormat.CODE_93,
        "שדרוג דחוס ובטוח יותר של קוד 39.",
        "קוד 93 נוצר כשיפור של קוד 39: הוא קצר יותר ויש בו שתי ספרות ביקורת לאמינות גבוהה.",
        "באורך משתנה, כל תווי ה־ASCII.",
        "דואר קנדה, תעשייה ולוגיסטיקה.",
        "אותיות באנגלית, ספרות וסימנים.",
        "CODE93",
    ),
    CODABAR(
        "Codabar", "קודבר", BarcodeCategory.LINEAR, BarcodeFormat.CODABAR,
        "ברקוד פשוט לספרות — בספריות ובבנקי דם.",
        "קודבר מקודד ספרות וכמה סימנים, עם תווי פתיחה וסגירה (A, B, C או D). הוא פשוט ועמיד, ולכן היה נפוץ מאוד בהדפסות ישנות.",
        "באורך משתנה. תווים: 0–9 ו־ - \$ : / . +",
        "ספריות, בנקי דם, משלוחים ישנים (FedEx).",
        "ספרות והסימנים ‎- \$ : / . +‎. אפשר להוסיף תו פתיחה וסגירה A–D.",
        "A40156B",
    ),
    ITF(
        "ITF", "ITF (שני מתוך חמישה משולב)", BarcodeCategory.LINEAR, BarcodeFormat.ITF,
        "ספרות בזוגות — על קרטונים וארגזים (ITF‑14).",
        "ב־ITF כל זוג ספרות מקודד יחד: ספרה אחת בפסים השחורים והשנייה ברווחים הלבנים. לכן מספר הספרות חייב להיות זוגי. גרסת ITF‑14 משמשת לסימון קרטונים של מוצרים.",
        "מספר זוגי של ספרות (עד 80).",
        "קרטונים וארגזים במחסנים, אריזות סיטונאיות.",
        "מספר זוגי של ספרות.",
        "15400141288763",
    ),
    DATA_BAR(
        "GS1 DataBar", "GS1 DataBar", BarcodeCategory.LINEAR, null,
        "ברקוד קומפקטי לפירות, ירקות ומוצרים טריים.",
        "GS1 DataBar (לשעבר RSS‑14) מקודד מספר מוצר בינלאומי (GTIN) בפחות מקום מ־EAN‑13, ולכן אפשר להדביק אותו גם על פרי בודד.",
        "14 ספרות (GTIN).",
        "פירות וירקות, קופונים, מוצרים טריים.",
        "", "",
    ),
    DATA_BAR_EXPANDED(
        "GS1 DataBar Expanded", "GS1 DataBar מורחב", BarcodeCategory.LINEAR, null,
        "DataBar שמחזיק גם תאריך תפוגה, משקל ומחיר.",
        "הגרסה המורחבת של DataBar יכולה להכיל, מלבד מספר המוצר, גם נתונים כמו תאריך תפוגה, משקל, מחיר ומספר אצווה.",
        "עד 74 ספרות או 41 תווים.",
        "בשר, גבינות ומוצרים במשקל, קופונים.",
        "", "",
    ),
    DATA_BAR_LIMITED(
        "GS1 DataBar Limited", "GS1 DataBar מוגבל", BarcodeCategory.LINEAR, null,
        "הגרסה הקטנה ביותר של DataBar.",
        "DataBar Limited נועד לפריטים קטנים מאוד, כמו מוצרי בריאות ותכשיטים. הוא תומך רק במספרי מוצר שמתחילים ב־0 או 1.",
        "14 ספרות.",
        "פריטי בריאות קטנים ותכשיטים.",
        "", "",
    ),
    DX_FILM_EDGE(
        "DX Film Edge", "DX (שולי פילם)", BarcodeCategory.LINEAR, null,
        "ברקוד שמודפס בשולי סרטי צילום.",
        "ברקוד DX מודפס על שולי סרטי צילום של 35 מ״מ, ומזהה את יצרן הפילם, סוג הפילם ומספר התמונה. הוא משמש מכונות פיתוח.",
        "מספר קטן של ספרות.",
        "סרטי צילום אנלוגיים.",
        "", "",
    );

    val canCreate: Boolean get() = writeFormat != null

    /** 2D symbologies accept any text (including structured payloads and Hebrew). */
    val acceptsFreeText: Boolean get() = category != BarcodeCategory.LINEAR

    val isProductCode: Boolean get() = this == EAN_13 || this == EAN_8 || this == UPC_A || this == UPC_E

    companion object {
        val creatable: List<BarcodeType> = entries.filter { it.canCreate }

        fun fromReader(format: BarcodeReader.Format): BarcodeType? = when (format) {
            BarcodeReader.Format.QR_CODE -> QR_CODE
            BarcodeReader.Format.MICRO_QR_CODE -> MICRO_QR
            BarcodeReader.Format.RMQR_CODE -> RMQR
            BarcodeReader.Format.AZTEC -> AZTEC
            BarcodeReader.Format.DATA_MATRIX -> DATA_MATRIX
            BarcodeReader.Format.PDF_417 -> PDF_417
            BarcodeReader.Format.MAXICODE -> MAXICODE
            BarcodeReader.Format.EAN_13 -> EAN_13
            BarcodeReader.Format.EAN_8 -> EAN_8
            BarcodeReader.Format.UPC_A -> UPC_A
            BarcodeReader.Format.UPC_E -> UPC_E
            BarcodeReader.Format.CODE_128 -> CODE_128
            BarcodeReader.Format.CODE_39 -> CODE_39
            BarcodeReader.Format.CODE_93 -> CODE_93
            BarcodeReader.Format.CODABAR -> CODABAR
            BarcodeReader.Format.ITF -> ITF
            BarcodeReader.Format.DATA_BAR -> DATA_BAR
            BarcodeReader.Format.DATA_BAR_EXPANDED -> DATA_BAR_EXPANDED
            BarcodeReader.Format.DATA_BAR_LIMITED -> DATA_BAR_LIMITED
            BarcodeReader.Format.DX_FILM_EDGE -> DX_FILM_EDGE
            else -> null
        }

        fun toReader(type: BarcodeType): BarcodeReader.Format = when (type) {
            QR_CODE -> BarcodeReader.Format.QR_CODE
            MICRO_QR -> BarcodeReader.Format.MICRO_QR_CODE
            RMQR -> BarcodeReader.Format.RMQR_CODE
            AZTEC -> BarcodeReader.Format.AZTEC
            DATA_MATRIX -> BarcodeReader.Format.DATA_MATRIX
            PDF_417 -> BarcodeReader.Format.PDF_417
            MAXICODE -> BarcodeReader.Format.MAXICODE
            EAN_13 -> BarcodeReader.Format.EAN_13
            EAN_8 -> BarcodeReader.Format.EAN_8
            UPC_A -> BarcodeReader.Format.UPC_A
            UPC_E -> BarcodeReader.Format.UPC_E
            CODE_128 -> BarcodeReader.Format.CODE_128
            CODE_39 -> BarcodeReader.Format.CODE_39
            CODE_93 -> BarcodeReader.Format.CODE_93
            CODABAR -> BarcodeReader.Format.CODABAR
            ITF -> BarcodeReader.Format.ITF
            DATA_BAR -> BarcodeReader.Format.DATA_BAR
            DATA_BAR_EXPANDED -> BarcodeReader.Format.DATA_BAR_EXPANDED
            DATA_BAR_LIMITED -> BarcodeReader.Format.DATA_BAR_LIMITED
            DX_FILM_EDGE -> BarcodeReader.Format.DX_FILM_EDGE
        }

        fun byName(name: String?): BarcodeType? = entries.firstOrNull { it.name == name }
    }
}
