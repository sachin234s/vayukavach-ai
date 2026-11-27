import {
  ACTION_BY_CATEGORY,
  CATEGORY_MAP,
  RegionalLanguage,
  SUPPORTED_LANGUAGES,
  UI_STRINGS,
  UiDictionary,
  WEATHER_CONDITIONS
} from './locales/dictionaries';
import { ActionItem, CpcbStatus, FutureOutlook, Language, SseAlertPayload } from './types';

export { SUPPORTED_LANGUAGES };

/**
 * Returns the Web Speech API BCP-47 voice tag for a supported Indian UI language.
 */
export function getSpeechLang(lang: Language): string {
  return SUPPORTED_LANGUAGES.find((l) => l.code === lang)?.speechLang || 'en-IN';
}

/**
 * Returns static UI copy for the selected regional language, falling back to English.
 */
export function getUiText(lang: Language): UiDictionary {
  return UI_STRINGS[lang] || UI_STRINGS.en;
}

const REGIONAL_CPCB: Record<
  RegionalLanguage,
  {
    high: string;
    mid: string;
    low: string;
    highWin: string;
    lowWin: string;
    normalGrap: string;
    grapPrefix: string;
  }
> = {
  kn: {
    high: 'ತೀವ್ರ ಉಸಿರಾಟದ ಅಪಾಯ. ಕಿಟಕಿಗಳನ್ನು ಮುಚ್ಚಿಡಿ; ಬೆಳಿಗ್ಗೆ/ಸಂಜೆ ಹೊರಗೆ ನಡೆಯಬೇಡಿ.',
    mid: 'ಹಿರಿಯರು ಮತ್ತು ಮಕ್ಕಳು ಹೊರಗೆ ಹೋಗುವುದನ್ನು ಮಿತಿಗೊಳಿಸಿ; N95 ಮಾಸ್ಕ್ ಧರಿಸಿ.',
    low: 'ಗಾಳಿ ಗುಣಮಟ್ಟ ಸುರಕ್ಷಿತವಾಗಿದೆ. ಹೊರಗೆ ನಡೆಯಲು ಮತ್ತು ಆಟವಾಡಲು ಸೂಕ್ತ.',
    highWin: 'ಹೊರಗೆ ಹೋಗಲು ಉತ್ತಮ ಸಮಯ: ಮಧ್ಯಾಹ್ನ 1:00 – 3:30',
    lowWin: 'ಹೊರಗೆ ಹೋಗಲು ಉತ್ತಮ ಸಮಯ: ಬೆಳಿಗ್ಗೆ 11:00 – ಸಂಜೆ 4:30',
    normalGrap: 'ಯಾವುದೇ GRAP ನಿರ್ಬಂಧಗಳಿಲ್ಲ.',
    grapPrefix: 'ಹಂತ '
  },
  ta: {
    high: 'கடுமையான சுவாச அபாயம். கதவுகளை மூடி உள்ளே இருக்கவும்; நடைப்பயிற்சி தவிர்க்கவும்.',
    mid: 'முதியவர்கள், குழந்தைகள் வெளியே செல்வதை குறைக்கவும்; N95 முகக்கவசம் அணியவும்.',
    low: 'காற்று சுத்தமாக உள்ளது. வெளிப்புற நடைப்பயிற்சிக்கு பாதுகாப்பானது.',
    highWin: 'வெளியே செல்ல சிறந்த நேரம்: மதியம் 1:00 – 3:30',
    lowWin: 'வெளியே செல்ல சிறந்த நேரம்: காலை 11:00 – மாலை 4:30',
    normalGrap: 'GRAP கட்டுப்பாடுகள் இல்லை.',
    grapPrefix: 'நிலை '
  },
  mr: {
    high: 'श्वसनाचा गंभीर धोका. दारे बंद ठेवा; सकाळ-संध्याकाळ बाहेर फिरणे टाळा.',
    mid: 'ज्येष्ठ व मुलांनी बाहेर जाणे टाळावे; बाहेर जाताना N95 मास्क वापरा.',
    low: 'हवा स्वच्छ आहे. बाहेर फिरण्यासाठी आणि खेळण्यासाठी सुरक्षित.',
    highWin: 'बाहेर जाण्याची उत्तम वेळ: दुपारी 1:00 – 3:30',
    lowWin: 'बाहेर जाण्याची उत्तम वेळ: सकाळी 11:00 – संध्याकाळी 4:30',
    normalGrap: 'कोणतेही GRAP निर्बंध नाहीत.',
    grapPrefix: 'टप्पा '
  },
  bn: {
    high: 'শ্বাসকষ্টের তীব্র ঝুঁকি। দরজা-জানালা বন্ধ রাখুন; সকাল-সন্ধ্যায় বাইরে হাঁটবেন না।',
    mid: 'প্রবীণ ও শিশুদের বাইরে যাওয়া সীমিত করুন; বাইরে N95 মাস্ক পরুন।',
    low: 'বাতাস পরিষ্কার। বাইরে হাঁটা ও খেলাধুলার জন্য নিরাপদ।',
    highWin: 'বাইরে যাওয়ার সেরা সময়: দুপুর ১:০০ – ৩:৩০',
    lowWin: 'বাইরে যাওয়ার সেরা সময়: সকাল ১১:০০ – বিকাল ৪:৩০',
    normalGrap: 'কোনো GRAP নিষেধাজ্ঞা নেই।',
    grapPrefix: 'ধাপ '
  }
};

/**
 * Translates CPCB status category, safety verdict, outdoor window, and GRAP stage advisory.
 */
export function translateCpcb(status: CpcbStatus, lang: Language) {
  if (lang === 'en') {
    return {
      category: status.category,
      verdict: status.safetyVerdictEn,
      window: status.safeOutdoorWindowEn,
      grap: status.grapAdvisoryEn
    };
  }
  if (lang === 'hi') {
    return {
      category: status.categoryHi,
      verdict: status.safetyVerdictHi,
      window: status.safeOutdoorWindowHi,
      grap: status.grapAdvisoryHi
    };
  }
  const t = REGIONAL_CPCB[lang];
  const verdict = status.aqi >= 301 ? t.high : status.aqi >= 101 ? t.mid : t.low;
  return {
    category: CATEGORY_MAP[status.category]?.[lang] || status.category,
    verdict,
    window: status.aqi >= 201 ? t.highWin : t.lowWin,
    grap:
      status.grapStage === 'NORMAL'
        ? t.normalGrap
        : `GRAP ${status.grapStage.replace('STAGE_', t.grapPrefix)}`
  };
}

/**
 * Translates weather condition label into the selected UI language.
 */
export function translateWeatherCondition(condEn: string, condHi: string, lang: Language): string {
  if (lang === 'en') return condEn;
  if (lang === 'hi') return condHi;
  return WEATHER_CONDITIONS[condEn]?.[lang] || condEn;
}

/**
 * Translates action cards across English, Hindi, Kannada, Tamil, Marathi, and Bengali.
 */
export function translateAction(
  action: ActionItem,
  lang: Language
): { title: string; desc: string } {
  if (lang === 'en') return { title: action.titleEn, desc: action.descriptionEn };
  if (lang === 'hi') return { title: action.titleHi, desc: action.descriptionHi };
  return ACTION_BY_CATEGORY[action.category]?.[lang] || ACTION_BY_CATEGORY.INDOOR_SHIELD[lang];
}

const OUTLOOK_ADVICE: Record<RegionalLanguage, { high: string; mid: string; low: string }> = {
  kn: {
    high: 'ಹಿರಿಯರನ್ನು ಮಧ್ಯಾಹ್ನ 12 ರವರೆಗೆ ಒಳಗೆ ಇರಿಸಿ; ಬಾಗಿಲುಗಳಿಗೆ ಒದ್ದೆ ಬಟ್ಟೆ ಮತ್ತು ಮೆಟ್ರೋ ಪ್ರಯಾಣ ಬಳಸಿ.',
    mid: 'ಶಾಲಾ ಬ್ಯಾಗ್‌ನಲ್ಲಿ N95 ಮಾಸ್ಕ್ ಇಡಿ; ಮಧ್ಯಾಹ್ನ 1:00–3:30 ನಡುವೆ ಹೊರಗೆ ಕೆಲಸ ಮುಗಿಸಿ.',
    low: 'ಗಾಳಿ ಸುಧಾರಣೆ! ಮಧ್ಯಾಹ್ನ 12–4 ಗಂಟೆ ನಡುವೆ ಕಿಟಕಿ ತೆರೆದು ಸುರಕ್ಷಿತವಾಗಿ ನಡೆಯಿರಿ.'
  },
  ta: {
    high: 'முதியவர்களை மதியம் 12 வரை உள்ளே வைக்கவும்; கதவுகளுக்கு ஈரத் துணி & மெட்ரோ பயணத்தை பயன்படுத்தவும்.',
    mid: 'பள்ளிப் பையில் N95 முகக்கவசம் வைக்கவும்; மதியம் 1:00–3:30 க்குள் வெளி வேலைகளை முடிக்கவும்.',
    low: 'காற்று தரம் மேம்படுகிறது! மதியம் 12–4 மணிக்குள் ஜன்னல்களைத் திறந்து பாதுகாப்பாக நடக்கவும்.'
  },
  mr: {
    high: 'ज्येष्ठांना दुपारी 12 पर्यंत घरात ठेवा; दाराखाली ओले कापड व सकाळी मेट्रो प्रवास करा.',
    mid: 'मुलांच्या दप्तरात N95 मास्क ठेवा; दुपारी 1:00–3:30 दरम्यान बाहेरील कामे उरका.',
    low: 'हवा सुधारत आहे! दुपारी 12–4 दरम्यान खिडक्या उघड्या ठेवा व सुरक्षित फेरफटका मारा.'
  },
  bn: {
    high: 'দুপুর ১২টা পর্যন্ত প্রবীণদের ঘরে রাখুন; দরজায় ভেজা কাপড় ও সকালে মেট্রো ব্যবহার করুন।',
    mid: 'স্কুল ব্যাগে N95 মাস্ক রাখুন; দুপুর ১:০০–৩:৩০ এর মধ্যে বাইরের কাজ সারুন।',
    low: 'বাতাসের মান ভালো হচ্ছে! দুপুর ১২–৪টার মধ্যে জানালা খুলুন ও নিরাপদে হাঁটুন।'
  }
};

/**
 * Translates 3-day proactive outlook summaries and AQI-tiered guidance.
 */
export function translateOutlook(
  day: FutureOutlook,
  lang: Language
): { weather: string; rec: string } {
  if (lang === 'en') return { weather: day.weatherSummaryEn, rec: day.recommendationEn };
  if (lang === 'hi') return { weather: day.weatherSummaryHi, rec: day.recommendationHi };
  const bucket = OUTLOOK_ADVICE[lang];
  const rec =
    day.projectedAqi >= 301 ? bucket.high : day.projectedAqi >= 201 ? bucket.mid : bucket.low;
  return { weather: day.weatherSummaryEn, rec };
}

const ALERT_TEMPLATES: Record<
  RegionalLanguage,
  { moveTitle: string; moveMsg: string; invTitle: string; invMsg: string }
> = {
  kn: {
    moveTitle: 'ಮುಂದೆ ಸ್ಮಾಗ್ ಹಾಟ್‌ಸ್ಪಾಟ್',
    moveMsg: 'ಹಸಿರು ಪರ್ಯಾಯ ಮಾರ್ಗಕ್ಕೆ ತಿರುಗಿ ಮತ್ತು N95 ಮಾಸ್ಕ್ ಸರಿಪಡಿಸಿ (~42% ಕಡಿಮೆ PM2.5).',
    invTitle: 'ಸಂಜೆ 7 ಗಂಟೆ ಥರ್ಮಲ್ ಇನ್ವರ್ಷನ್ ಎಚ್ಚರಿಕೆ',
    invMsg: 'ಸಂಜೆ ಗಾಳಿ ಹದಗೆಡಲಿದೆ. ಬಾಗಿಲು ಅಂತರ ಮುಚ್ಚಿ ಮತ್ತು ಒಳಾಂಗಣ ರಕ್ಷಣೆ ಪ್ರಾರಂಭಿಸಿ.'
  },
  ta: {
    moveTitle: 'முன்னால் புகை மண்டலம்',
    moveMsg: 'பசுமை வழித்தடத்தில் செல்லவும் மற்றும் N95 முகக்கவசத்தை இறுக்கமாக அணியவும்.',
    invTitle: 'மாலை 7 மணி புகை எச்சரிக்கை',
    invMsg: 'மாலை காற்று தரம் குறைய வாய்ப்புள்ளது; கதவுகளை மூடி சமையல் exhaust இயக்கவும்.'
  },
  mr: {
    moveTitle: 'पुढे स्मॉग हॉटस्पॉट',
    moveMsg: 'हिरव्या पर्यायी मार्गाने जा आणि N95 मास्क तपासा (~42% कमी PM2.5).',
    invTitle: 'संध्याकाळी 7 थर्मल इन्व्हर्जन इशारा',
    invMsg: 'संध्याकाळी प्रदूषण वाढेल; दारे बंद करून ओल्या कापडाचा अडथळा लावा.'
  },
  bn: {
    moveTitle: 'সামনে স্মগ হটস্পট',
    moveMsg: 'সবুজ বিকল্প রাস্তায় যান এবং N95 মাস্ক ঠিক করে পরুন (~৪২% কম PM2.5)।',
    invTitle: 'সন্ধ্যা ৭টা থার্মাল ইনভার্সন সতর্কতা',
    invMsg: 'সন্ধ্যায় বাতাস খারাপ হতে পারে; দরজা-জানালা বন্ধ করে ঘরের সুরক্ষা নিন।'
  }
};

/**
 * Translates real-time SSE smog alerts into the active household language.
 */
export function translateAlert(
  alert: SseAlertPayload,
  lang: Language
): { title: string; msg: string } {
  if (lang === 'en') return { title: alert.titleEn, msg: alert.messageEn };
  if (lang === 'hi') return { title: alert.titleHi, msg: alert.messageHi };
  const t = ALERT_TEMPLATES[lang];
  return alert.alertType === 'MOVING_INTERCEPTION'
    ? { title: `${t.moveTitle} (${alert.aqi} AQI)`, msg: t.moveMsg }
    : { title: `${t.invTitle} (${alert.aqi} AQI)`, msg: t.invMsg };
}
