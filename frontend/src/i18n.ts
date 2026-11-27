import { ActionItem, CpcbStatus, FutureOutlook, Language, SseAlertPayload } from './types';

export interface LanguageOption {
  code: Language;
  shortLabel: string;
  nativeName: string;
  speechLang: string;
}

export const SUPPORTED_LANGUAGES: LanguageOption[] = [
  { code: 'en', shortLabel: 'EN', nativeName: 'English', speechLang: 'en-IN' },
  { code: 'hi', shortLabel: 'हिं', nativeName: 'हिन्दी', speechLang: 'hi-IN' },
  { code: 'kn', shortLabel: 'ಕನ್', nativeName: 'ಕನ್ನಡ', speechLang: 'kn-IN' },
  { code: 'ta', shortLabel: 'தமி', nativeName: 'தமிழ்', speechLang: 'ta-IN' },
  { code: 'mr', shortLabel: 'मरा', nativeName: 'मराठी', speechLang: 'mr-IN' },
  { code: 'bn', shortLabel: 'বাং', nativeName: 'বাংলা', speechLang: 'bn-IN' }
];

export function getSpeechLang(lang: Language): string {
  return SUPPORTED_LANGUAGES.find((l) => l.code === lang)?.speechLang || 'en-IN';
}

interface UiDictionary {
  searchPlaceholder: string;
  allFamily: string;
  liveShieldTab: string;
  historyTab: string;
  top3Actions: string;
  pm25Saved: string;
  co2Saved: string;
  doneBtn: string;
  listenBtn: string;
  wellnessTitle: string;
  fresh: string;
  mildIrritation: string;
  breathless: string;
  forecast12hTitle: string;
  forecastSeniorTitle: string;
  mapTitle: string;
  pinHazardBtn: string;
  historyTitle: string;
  outlookTitle: string;
  simMoveBtn: string;
  simInversionBtn: string;
  seniorView: string;
  easyViewOn: string;
  addManage: string;
}

const UI_STRINGS: Record<Language, UiDictionary> = {
  en: {
    searchPlaceholder: 'Search city or area (e.g. Dwarka, Indiranagar)...',
    allFamily: 'All Family',
    liveShieldTab: 'Live Air Shield',
    historyTab: '7-Day History & 3-Day Outlook',
    top3Actions: 'Top 3 Smart Actions',
    pm25Saved: 'PM2.5 Exposure Saved',
    co2Saved: 'CO2 Emissions Saved',
    doneBtn: 'Done ✓',
    listenBtn: 'Listen',
    wellnessTitle: 'Quick Family Wellness Check-In',
    fresh: 'Fresh',
    mildIrritation: 'Mild Irritation',
    breathless: 'Breathless',
    forecast12hTitle: '12-Hour Thermal Inversion & Safe-Hour Band',
    forecastSeniorTitle: 'Next 12 Hours: GO / WAIT / AVOID',
    mapTitle: 'Safe Corridor & Community Hazard Map',
    pinHazardBtn: '1-Tap Pin Smoke Hazard',
    historyTitle: 'Last 7 Days AQI, Weather & Exposure History',
    outlookTitle: 'Next 3 Days Outlook & Future Recommendations',
    simMoveBtn: 'Simulate Moving into Smog Hotspot',
    simInversionBtn: 'Simulate 7 PM Inversion Spike',
    seniorView: 'Senior View',
    easyViewOn: 'Easy View ON',
    addManage: 'Add / Manage'
  },
  hi: {
    searchPlaceholder: 'कोई भी शहर या इलाका खोजें...',
    allFamily: 'पूरा परिवार',
    liveShieldTab: 'लाइव सुरक्षा',
    historyTab: '7-दिन इतिहास व 3-दिन सुझाव',
    top3Actions: 'आज के 3 प्रमुख बचाव कदम',
    pm25Saved: 'PM2.5 बचाव',
    co2Saved: 'CO2 बचत',
    doneBtn: 'किया ✓',
    listenBtn: 'सुनें',
    wellnessTitle: 'परिवार का दैनिक स्वास्थ्य हाल',
    fresh: 'ताज़ा',
    mildIrritation: 'हल्की खराश',
    breathless: 'सांस में भारीपन',
    forecast12hTitle: '12 घंटे का स्मॉग पूर्वानुमान',
    forecastSeniorTitle: 'अगले 12 घंटे: जाएं / रुकें / बचें',
    mapTitle: 'सुरक्षित मार्ग और सामुदायिक स्मॉग पिन',
    pinHazardBtn: '1-टैप धुआं पिन करें',
    historyTitle: 'पिछले 7 दिनों का AQI और मौसम इतिहास',
    outlookTitle: 'अगले 3 दिनों का पूर्वानुमान व सुझाव',
    simMoveBtn: 'स्मॉग ज़ोन में जाने का डेमो',
    simInversionBtn: 'शाम 7 बजे इन्वर्जन डेमो',
    seniorView: 'सीनियर व्यू',
    easyViewOn: 'आसान व्यू चालू',
    addManage: 'जोड़ें / प्रबंधित करें'
  },
  kn: {
    searchPlaceholder: 'ನಗರ ಅಥವಾ ಪ್ರದೇಶವನ್ನು ಹುಡುಕಿ (ಉದಾ. ಇಂದಿರಾನಗರ)...',
    allFamily: 'ಇಡೀ ಕುಟುಂಬ',
    liveShieldTab: 'ಲೈವ್ ವಾಯು ರಕ್ಷಣೆ',
    historyTab: '7-ದಿನ ಇತಿಹಾಸ ಮತ್ತು 3-ದಿನ ಸಲಹೆ',
    top3Actions: 'ಇಂದಿನ 3 ಪ್ರಮುಖ ರಕ್ಷಣಾ ಕ್ರಮಗಳು',
    pm25Saved: 'PM2.5 ಉಳಿತಾಯ',
    co2Saved: 'CO2 ಉಳಿತಾಯ',
    doneBtn: 'ಮುಗಿಯಿತು ✓',
    listenBtn: 'ಕೇಳಿ',
    wellnessTitle: 'ಕುಟುಂಬದ ಆರೋಗ್ಯ ತಪಾಸಣೆ',
    fresh: 'ತಾಜಾ',
    mildIrritation: 'ಸ್ವಲ್ಪ ಕಿರಿಕಿರಿ',
    breathless: 'ಉಸಿರಾಟದ ತೊಂದರೆ',
    forecast12hTitle: '12 ಗಂಟೆಗಳ ಸ್ಮಾಗ್ ಮುನ್ಸೂಚನೆ',
    forecastSeniorTitle: 'ಮುಂದಿನ 12 ಗಂಟೆ: ಹೋಗಿ / ಕಾಯಿರಿ / ತಪ್ಪಿಸಿ',
    mapTitle: 'ಸುರಕ್ಷಿತ ಮಾರ್ಗ ಮತ್ತು ಸ್ಮಾಗ್ ನಕ್ಷೆ',
    pinHazardBtn: 'ಹೊಗೆ ಅಪಾಯ ಪಿನ್ ಮಾಡಿ',
    historyTitle: 'ಕಳೆದ 7 ದಿನಗಳ AQI ಮತ್ತು ಹವಾಮಾನ ಇತಿಹಾಸ',
    outlookTitle: 'ಮುಂದಿನ 3 ದಿನಗಳ ಮುನ್ಸೂಚನೆ ಮತ್ತು ಸಲಹೆಗಳು',
    simMoveBtn: 'ಸ್ಮಾಗ್ ವಲಯ ಪ್ರವೇಶ ಡೆಮೊ',
    simInversionBtn: 'ಸಂಜೆ 7 ಗಂಟೆ ಇನ್ವರ್ಷನ್ ಡೆಮೊ',
    seniorView: 'ಹಿರಿಯರ ನೋಟ',
    easyViewOn: 'ಸುಲಭ ನೋಟ ಚಾಲೂ',
    addManage: 'ಸೇರಿಸಿ / ನಿರ್ವಹಿಸಿ'
  },
  ta: {
    searchPlaceholder: 'நகரம் அல்லது பகுதியைத் தேடுங்கள்...',
    allFamily: 'முழு குடும்பம்',
    liveShieldTab: 'நேரடி காற்று பாதுகாப்பு',
    historyTab: '7-நாள் வரலாறு & 3-நாள் கணிப்பு',
    top3Actions: 'இன்றைய 3 முக்கிய பாதுகாப்பு படிகள்',
    pm25Saved: 'PM2.5 சேமிப்பு',
    co2Saved: 'CO2 சேமிப்பு',
    doneBtn: 'முடிந்தது ✓',
    listenBtn: 'கேளுங்கள்',
    wellnessTitle: 'குடும்ப நலப் பதிவு',
    fresh: 'புத்துணர்ச்சி',
    mildIrritation: 'லேசான எரிச்சல்',
    breathless: 'மூச்சுத் திணறல்',
    forecast12hTitle: '12 மணி நேர காற்று முன்னறிவிப்பு',
    forecastSeniorTitle: 'அடுத்த 12 மணி: செல்லலாம் / காத்திரு / தவிர்க்கவும்',
    mapTitle: 'பாதுகாப்பான வழி & புகை வரைபடம்',
    pinHazardBtn: 'புகை அபாயம் குறி',
    historyTitle: 'கடந்த 7 நாட்கள் AQI & வானிலை வரலாறு',
    outlookTitle: 'அடுத்த 3 நாட்கள் முன்னறிவிப்பு & பரிந்துரைகள்',
    simMoveBtn: 'மாசு மண்டல நுழைவு டெமோ',
    simInversionBtn: 'மாலை 7 மணி புகை டெமோ',
    seniorView: 'மூத்தோர் பார்வை',
    easyViewOn: 'எளிய பார்வை ON',
    addManage: 'சேர் / நிர்வகி'
  },
  mr: {
    searchPlaceholder: 'शहर किंवा परिसर शोधा (उदा. शिवाजीनगर, वांद्रे)...',
    allFamily: 'संपूर्ण कुटुंब',
    liveShieldTab: 'लाइव्ह वायू सुरक्षा',
    historyTab: '7-दिवस इतिहास व 3-दिवस सल्ला',
    top3Actions: 'आजचे 3 प्रमुख बचाव उपाय',
    pm25Saved: 'PM2.5 बचत',
    co2Saved: 'CO2 बचत',
    doneBtn: 'पूर्ण ✓',
    listenBtn: 'ऐका',
    wellnessTitle: 'कुटुंब आरोग्य तपासणी',
    fresh: 'ताजेतवाने',
    mildIrritation: 'थोडा त्रास',
    breathless: 'श्वास घेण्यास त्रास',
    forecast12hTitle: '12 तासांचा स्मॉग अंदाज',
    forecastSeniorTitle: 'पुढील 12 तास: जा / थांबा / टाळा',
    mapTitle: 'सुरक्षित मार्ग आणि स्मॉग नकाशा',
    pinHazardBtn: 'धूर धोका पिन करा',
    historyTitle: 'मागील 7 दिवसांचा AQI व हवामान इतिहास',
    outlookTitle: 'पुढील 3 दिवसांचा अंदाज आणि उपाय',
    simMoveBtn: 'स्मॉग झोन प्रवेश डेमो',
    simInversionBtn: 'संध्याकाळी 7 स्मॉग डेमो',
    seniorView: 'ज्येष्ठ नागरिक व्ह्यू',
    easyViewOn: 'सोपा व्ह्यू सुरू',
    addManage: 'जोडा / व्यवस्थापित करा'
  },
  bn: {
    searchPlaceholder: 'শহর বা এলাকা খুঁজুন (যেমন বালিগঞ্জ, সল্টলেক)...',
    allFamily: 'পুরো পরিবার',
    liveShieldTab: 'লাইভ বায়ু সুরক্ষা',
    historyTab: '৭-দিনের ইতিহাস ও ৩-দিনের পরামর্শ',
    top3Actions: 'আজকের ৩টি প্রধান সুরক্ষা পদক্ষেপ',
    pm25Saved: 'PM2.5 সাশ্রয়',
    co2Saved: 'CO2 সাশ্রয়',
    doneBtn: 'সম্পন্ন ✓',
    listenBtn: 'শুনুন',
    wellnessTitle: 'পারিবারিক স্বাস্থ্য চেক-ইন',
    fresh: 'সতেজ',
    mildIrritation: 'হালকা অস্বস্তি',
    breathless: 'শ্বাসকষ্ট',
    forecast12hTitle: '১২ ঘণ্টার স্মগ পূর্বাভাস',
    forecastSeniorTitle: 'পরবর্তী ১২ ঘণ্টা: যান / অপেক্ষা / এড়িয়ে চলুন',
    mapTitle: 'নিরাপদ রুট ও স্মগ মানচিত্র',
    pinHazardBtn: 'ধোঁয়া পিন করুন',
    historyTitle: 'গত ৭ দিনের AQI ও আবহাওয়ার ইতিহাস',
    outlookTitle: 'পরবর্তী ৩ দিনের পূর্বাভাস ও পরামর্শ',
    simMoveBtn: 'স্মগ হটস্পট প্রবেশ ডেমো',
    simInversionBtn: 'সন্ধ্যা ৭টা স্মগ ডেমো',
    seniorView: 'সিনিয়র ভিউ',
    easyViewOn: 'সহজ ভিউ চালু',
    addManage: 'যোগ / পরিচালনা'
  }
};

export function getUiText(lang: Language): UiDictionary {
  return UI_STRINGS[lang] || UI_STRINGS.en;
}

const CATEGORY_MAP: Record<string, Record<Language, string>> = {
  Good: { en: 'Good', hi: 'अच्छा', kn: 'ಉತ್ತಮ', ta: 'நல்லது', mr: 'चांगली', bn: 'ভালো' },
  Satisfactory: { en: 'Satisfactory', hi: 'संतोषजनक', kn: 'ತೃಪ್ತಿಕರ', ta: 'திருப்திகரம்', mr: 'समाधानकारक', bn: 'সন্তোষজনক' },
  'Moderately Polluted': { en: 'Moderately Polluted', hi: 'मध्यम प्रदूषित', kn: 'ಮಧ್ಯಮ ಮಾಲಿನ್ಯ', ta: 'மிதமான மாசு', mr: 'मध्यम प्रदूषित', bn: 'মাঝারি দূষিত' },
  Poor: { en: 'Poor', hi: 'खराब', kn: 'ಕಳಪೆ', ta: 'மோசம்', mr: 'वाईट', bn: 'খারাপ' },
  'Very Poor': { en: 'Very Poor', hi: 'बहुत खराब', kn: 'ಅತ್ಯಂತ ಕಳಪೆ', ta: 'மிக மோசம்', mr: 'अत्यंत वाईट', bn: 'খুব খারাপ' },
  Severe: { en: 'Severe', hi: 'गंभीर', kn: 'ತೀವ್ರ ಗಂಭೀರ', ta: 'கடுமை', mr: 'गंभीर', bn: 'তীব্র বিপজ্জনক' }
};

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

  const cat = CATEGORY_MAP[status.category]?.[lang] || status.category;
  const aqi = status.aqi;

  const verdicts: Record<Exclude<Language, 'en' | 'hi'>, { high: string; mid: string; low: string; win: string; grap: string }> = {
    kn: {
      high: 'ತೀವ್ರ ಉಸಿರಾಟದ ಅಪಾಯ. ಕಿಟಕಿಗಳನ್ನು ಮುಚ್ಚಿಡಿ; ಬೆಳಿಗ್ಗೆ/ಸಂಜೆ ಹೊರಗೆ ನಡೆಯಬೇಡಿ.',
      mid: 'ಹಿರಿಯರು ಮತ್ತು ಮಕ್ಕಳು ಹೊರಗೆ ಹೋಗುವುದನ್ನು ಮಿತಿಗೊಳಿಸಿ; N95 ಮಾಸ್ಕ್ ಧರಿಸಿ.',
      low: 'ಗಾಳಿ ಗುಣಮಟ್ಟ ಸುರಕ್ಷಿತವಾಗಿದೆ. ಹೊರಗೆ ನಡೆಯಲು ಮತ್ತು ಆಟವಾಡಲು ಸೂಕ್ತ.',
      win: aqi >= 201 ? 'ಹೊರಗೆ ಹೋಗಲು ಉತ್ತಮ ಸಮಯ: ಮಧ್ಯಾಹ್ನ 1:00 – 3:30' : 'ಹೊರಗೆ ಹೋಗಲು ಉತ್ತಮ ಸಮಯ: ಬೆಳಿಗ್ಗೆ 11:00 – ಸಂಜೆ 4:30',
      grap: status.grapStage === 'NORMAL' ? 'ಯಾವುದೇ GRAP ನಿರ್ಬಂಧಗಳಿಲ್ಲ.' : `GRAP ${status.grapStage.replace('STAGE_', 'ಹಂತ ')} ಜಾರಿಯಲ್ಲಿದೆ: ಧೂಳು ನಿಯಂತ್ರಣ ಮತ್ತು ಒಳಾಂಗಣ ರಕ್ಷಣೆ ಪಾಲಿಸಿ.`
    },
    ta: {
      high: 'கடுமையான சுவாச அபாயம். கதவுகளை மூடி உள்ளே இருக்கவும்; நடைப்பயிற்சி தவிர்க்கவும்.',
      mid: 'முதியவர்கள், குழந்தைகள் வெளியே செல்வதை குறைக்கவும்; N95 முகக்கவசம் அணியவும்.',
      low: 'காற்று சுத்தமாக உள்ளது. வெளிப்புற நடைப்பயிற்சிக்கு பாதுகாப்பானது.',
      win: aqi >= 201 ? 'வெளியே செல்ல சிறந்த நேரம்: மதியம் 1:00 – 3:30' : 'வெளியே செல்ல சிறந்த நேரம்: காலை 11:00 – மாலை 4:30',
      grap: status.grapStage === 'NORMAL' ? 'GRAP கட்டுப்பாடுகள் இல்லை.' : `GRAP ${status.grapStage.replace('STAGE_', 'நிலை ')} அமலில் உள்ளது: தூசி கட்டுப்பாடு மற்றும் N95 முகக்கவசம் அணியவும்.`
    },
    mr: {
      high: 'श्वसनाचा गंभीर धोका. दारे बंद ठेवा; सकाळ-संध्याकाळ बाहेर फिरणे टाळा.',
      mid: 'ज्येष्ठ व मुलांनी बाहेर जाणे टाळावे; बाहेर जाताना N95 मास्क वापरा.',
      low: 'हवा स्वच्छ आहे. बाहेर फिरण्यासाठी आणि खेळण्यासाठी सुरक्षित.',
      win: aqi >= 201 ? 'बाहेर जाण्याची उत्तम वेळ: दुपारी 1:00 – 3:30' : 'बाहेर जाण्याची उत्तम वेळ: सकाळी 11:00 – संध्याकाळी 4:30',
      grap: status.grapStage === 'NORMAL' ? 'कोणतेही GRAP निर्बंध नाहीत.' : `GRAP ${status.grapStage.replace('STAGE_', 'टप्पा ')} लागू: धूळ नियंत्रण आणि घरगुती सुरक्षा पाळा.`
    },
    bn: {
      high: 'শ্বাসকষ্টের তীব্র ঝুঁকি। দরজা-জানালা বন্ধ রাখুন; সকাল-সন্ধ্যায় বাইরে হাঁটবেন না।',
      mid: 'প্রবীণ ও শিশুদের বাইরে যাওয়া সীমিত করুন; বাইরে N95 মাস্ক পরুন।',
      low: 'বাতাস পরিষ্কার। বাইরে হাঁটা ও খেলাধুলার জন্য নিরাপদ।',
      win: aqi >= 201 ? 'বাইরে যাওয়ার সেরা সময়: দুপুর ১:০০ – ৩:৩০' : 'বাইরে যাওয়ার সেরা সময়: সকাল ১১:০০ – বিকাল ৪:৩০',
      grap: status.grapStage === 'NORMAL' ? 'কোনো GRAP নিষেধাজ্ঞা নেই।' : `GRAP ${status.grapStage.replace('STAGE_', 'ধাপ ')} সক্রিয়: ধুলা নিয়ন্ত্রণ ও ঘরের ভেতর সুরক্ষা বজায় রাখুন।`
    }
  };

  const t = verdicts[lang];
  const verdict = aqi >= 301 ? t.high : aqi >= 101 ? t.mid : t.low;
  return { category: cat, verdict, window: t.win, grap: t.grap };
}

const WEATHER_CONDITIONS: Record<string, Record<Language, string>> = {
  'Severe Urban Smog': { en: 'Severe Urban Smog', hi: 'घना स्मॉग', kn: 'ತೀವ್ರ ನಗರ ಸ್ಮಾಗ್', ta: 'கடும் நகரப் புகைமூட்டம்', mr: 'तीव्र नागरी स्मॉग', bn: 'তীব্র শহুরে ধোঁয়াশা' },
  'Haze & Smog': { en: 'Haze & Smog', hi: 'धुंध और स्मॉग', kn: 'ಮಂಜು ಮತ್ತು ಸ್ಮಾಗ್', ta: 'பனி & புகைமூட்டம்', mr: 'धुके आणि स्मॉग', bn: 'কুয়াশা ও ধোঁয়াশা' },
  'Dense Winter Smog': { en: 'Dense Winter Smog', hi: 'घना सर्दी का स्मॉग', kn: 'ದಟ್ಟ ಚಳಿಗಾಲದ ಸ್ಮಾಗ್', ta: 'அடர் குளிர் புகைமூட்டம்', mr: 'दाट हिवाळी स्मॉग', bn: 'ঘন শীতকালীন ধোঁয়াশা' },
  'Thermal Haze': { en: 'Thermal Haze', hi: 'सर्द धुंध', kn: 'ತಾಪಮಾನ ಮಂಜು', ta: 'வெப்பப் புகைப்படலம்', mr: 'थर्मल धुके', bn: 'তাপীয় কুয়াশা' },
  'Pleasant Breeze': { en: 'Pleasant Breeze', hi: 'सुहावनी हवा', kn: 'ಆಹ್ಲಾದಕರ ಗಾಳಿ', ta: 'இதமான தென்றல்', mr: 'आल्हाददायक वारा', bn: 'মনোরম বাতাস' },
  'Coastal Haze': { en: 'Coastal Haze', hi: 'तटीय धुंध', kn: 'ಕರಾವಳಿ ಮಂಜು', ta: 'கடற்கரைப் பனி', mr: 'किनारी धुके', bn: 'উপকূলীয় কুয়াশা' },
  'Evening Mist & Smog': { en: 'Evening Mist & Smog', hi: 'शाम की धुंध और स्मॉग', kn: 'ಸಂಜೆ ಮಂಜು ಮತ್ತು ಸ್ಮಾಗ್', ta: 'மாலை பனி & புகை', mr: 'संध्याकाळचे धुके', bn: 'সন্ধ্যার কুয়াশা ও ধোঁয়াশা' },
  'Crisp Winter Sun': { en: 'Crisp Winter Sun', hi: 'हल्की सर्द धूप', kn: 'ಚಳಿಗಾಲದ ಬಿಸಿಲು', ta: 'குளிர்கால வெயில்', mr: 'हिवाळी ऊन', bn: 'শীতের রোদ' },
  'Clear Sky': { en: 'Clear Sky', hi: 'साफ़ आसमान', kn: 'ಸ್ಪಷ್ಟ ಆಕಾಶ', ta: 'தெளிவான வானம்', mr: 'स्वच्छ आकाश', bn: 'পরিষ্কার আকাশ' },
  'Partly Cloudy': { en: 'Partly Cloudy', hi: 'आंशिक बादल', kn: 'ಭಾಗಶಃ ಮೋಡ', ta: 'பகுதி மேகமூட்டம்', mr: 'अंशतः ढगाळ', bn: 'আংশিক মেঘলা' }
};

export function translateWeatherCondition(condEn: string, condHi: string, lang: Language): string {
  if (lang === 'en') return condEn;
  if (lang === 'hi') return condHi;
  return WEATHER_CONDITIONS[condEn]?.[lang] || condEn;
}

const ACTION_BY_CATEGORY: Record<string, Record<Exclude<Language, 'en' | 'hi'>, { title: string; desc: string }>> = {
  INDOOR_SHIELD: {
    kn: { title: 'ಬಾಗಿಲು ಕೆಳಗೆ ಒದ್ದೆ ಬಟ್ಟೆ + ಹಬೆ ತೆಗೆದುಕೊಳ್ಳಿ', desc: 'ಬಾಗಿಲು ಅಂತರದಲ್ಲಿ ಒದ್ದೆ ಬಟ್ಟೆ ಇಟ್ಟು ಹಿರಿಯರನ್ನು ಒಳಗೆ ಇರಿಸಿ; ಗಂಟಲು ಆರಾಮಕ್ಕೆ 5 ನಿಮಿಷ ಹಬೆ ತೆಗೆದುಕೊಳ್ಳಿ.' },
    ta: { title: 'கதவு இடைவெளியில் ஈரத் துணி + நீராவி பிடிக்கவும்', desc: 'சூரிய உதயம்/மாலை நேரத்தில் கதவுகளை ஈரத் துணியால் மூடி உள்ளே இருக்கவும்.' },
    mr: { title: 'दाराखाली ओले कापड ठेवा व घरात राहा', desc: 'मुख्य दाराच्या फटीत ओले कापड ठेवा आणि सकाळी 11:30 पूर्वी बाहेर जाणे टाळा.' },
    bn: { title: 'দরজার নিচে ভেজা কাপড় দিন ও ঘরে থাকুন', desc: 'সন্ধ্যা ও ভোরে দরজার ফাঁকে ভেজা কাপড় রাখুন এবং প্রবীণদের ঘরে রাখুন।' }
  },
  COMMUTE_SWITCH: {
    kn: { title: 'ಸ್ಕೂಟರ್ ಬದಲು AC ಮೆಟ್ರೋ + N95 ಮಾಸ್ಕ್ ಬಳಸಿ', desc: 'ಟ್ರಾಫಿಕ್ ಹೊಗೆಯಿಂದ ತಪ್ಪಿಸಿಕೊಳ್ಳಲು AC ಮೆಟ್ರೋ ಆಯ್ಕೆಮಾಡಿ ಮತ್ತು N95 ಮಾಸ್ಕ್ ಮೂಗಿನ ಕ್ಲಿಪ್ ಸರಿಪಡಿಸಿ.' },
    ta: { title: 'இருசக்கர வாகனத்திற்கு பதில் AC மெட்ரோ + N95', desc: 'போக்குவரத்து புகையை தவிர்க்க AC மெட்ரோவில் செல்லவும்; N95 முகக்கவசம் இறுக்கமாக அணியவும்.' },
    mr: { title: 'दुचाकीऐवजी AC मेट्रो व N95 मास्क वापरा', desc: 'ट्रॅफिक धुरापासून वाचण्यासाठी AC मेट्रो निवडा आणि N95 नाकावर घट्ट बसवा.' },
    bn: { title: 'স্কুটারের বদলে এসি মেট্রো ও N95 মাস্ক নিন', desc: 'রাস্তার ধোঁয়া এড়াতে এসি মেট্রো ব্যবহার করুন এবং N95 নাকের ক্লিপ চেক করুন।' }
  },
  HOUSEHOLD_HYGIENE: {
    kn: { title: 'ಒಣ ಪೊರಕೆ ಬದಲು ಒದ್ದೆ ಒರೆಸಿ + ಒಗ್ಗರಣೆ ಎಕ್ಸಾಸ್ಟ್', desc: 'ಧೂಳು ಹಾರದಂತೆ ನೆಲವನ್ನು ಒದ್ದೆ ಬಟ್ಟೆಯಿಂದ ಒರೆಸಿ ಮತ್ತು ಅಡುಗೆ ಒಗ್ಗರಣೆ ಸಮಯದಲ್ಲಿ ಎಕ್ಸಾಸ್ಟ್ ಫ್ಯಾನ್ ಚಾಲೂ ಇಡಿ.' },
    ta: { title: 'உலர் துடைப்புக்கு பதில் ஈரத் துடைப்பு + Exhaust', desc: 'தூசி பறக்காமல் இருக்க ஈரத் துடைப்பு செய்யவும்; சமையல் தாளிப்பின் போது exhaust fan இயக்கவும்.' },
    mr: { title: 'कोरड्या झाडूपेक्षा ओले पुसणे + स्वयंपाकघर एक्झॉस्ट', desc: 'धूळ उडू नये म्हणून ओल्या फडक्याने फरशी पुसा आणि फोडणीच्या वेळी एक्झॉस्ट फॅन सुरू ठेवा.' },
    bn: { title: 'শুকনো ঝাড়ুর বদলে ভেজা মোছা ও রান্নাঘরে এগজস্ট', desc: 'ধুলা না ওড়াতে ভেজা কাপড়ে ঘর মুছুন এবং ফোড়নের সময় কিচেন এগজস্ট চালু রাখুন।' }
  },
  REROUTE_MASK: {
    kn: { title: 'ಹಸಿರು ಮಾರ್ಗಕ್ಕೆ ಬದಲಿಸಿ + N95 ಮಾಸ್ಕ್ ಪರಿಶೀಲಿಸಿ', desc: 'ಮುಂದೆ ತೀವ್ರ ಸ್ಮಾಗ್ ವಲಯವಿದೆ; ಪರ್ಯಾಯ ಹಸಿರು ಮಾರ್ಗದ ಮೂಲಕ ತೆರಳಿ.' },
    ta: { title: 'பசுமை வழித்தடத்திற்கு மாறவும் + N95 சோதனை', desc: 'முன்னால் அதிக மாசு மண்டலம் உள்ளது; மாற்று பசுமை வழியில் செல்லவும்.' },
    mr: { title: 'ग्रीन कॉरिडॉरने जा + N95 मास्क तपासा', desc: 'पुढे जास्त प्रदूषण आहे; पर्यायी हिरव्या मार्गाचा वापर करा.' },
    bn: { title: 'সবুজ পথ বেছে নিন + N95 মাস্ক পরীক্ষা করুন', desc: 'সামনে তীব্র ধোঁয়াশা জোন; বিকল্প সবুজ রাস্তা দিয়ে যান।' }
  }
};

export function translateAction(action: ActionItem, lang: Language): { title: string; desc: string } {
  if (lang === 'en') return { title: action.titleEn, desc: action.descriptionEn };
  if (lang === 'hi') return { title: action.titleHi, desc: action.descriptionHi };
  const mapped = ACTION_BY_CATEGORY[action.category]?.[lang];
  if (mapped) return mapped;
  return ACTION_BY_CATEGORY.INDOOR_SHIELD[lang];
}

export function translateOutlook(day: FutureOutlook, lang: Language): { weather: string; rec: string } {
  if (lang === 'en') return { weather: day.weatherSummaryEn, rec: day.recommendationEn };
  if (lang === 'hi') return { weather: day.weatherSummaryHi, rec: day.recommendationHi };
  const adviceByLang: Record<Exclude<Language, 'en' | 'hi'>, { high: string; mid: string; low: string }> = {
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
  const bucket = adviceByLang[lang];
  const rec = day.projectedAqi >= 301 ? bucket.high : day.projectedAqi >= 201 ? bucket.mid : bucket.low;
  return { weather: day.weatherSummaryEn, rec };
}

export function translateAlert(alert: SseAlertPayload, lang: Language): { title: string; msg: string } {
  if (lang === 'en') return { title: alert.titleEn, msg: alert.messageEn };
  if (lang === 'hi') return { title: alert.titleHi, msg: alert.messageHi };
  const isMove = alert.alertType === 'MOVING_INTERCEPTION';
  const map: Record<Exclude<Language, 'en' | 'hi'>, { moveTitle: string; moveMsg: string; invTitle: string; invMsg: string }> = {
    kn: {
      moveTitle: `ಮುಂದೆ ಸ್ಮಾಗ್ ಹಾಟ್‌ಸ್ಪಾಟ್ (${alert.aqi} AQI)`,
      moveMsg: 'ಹಸಿರು ಪರ್ಯಾಯ ಮಾರ್ಗಕ್ಕೆ ತಿರುಗಿ ಮತ್ತು N95 ಮಾಸ್ಕ್ ಸರಿಪಡಿಸಿ (~42% ಕಡಿಮೆ PM2.5).',
      invTitle: `ಸಂಜೆ 7 ಗಂಟೆ ಥರ್ಮಲ್ ಇನ್ವರ್ಷನ್ ಎಚ್ಚರಿಕೆ (${alert.aqi} AQI)`,
      invMsg: 'ಸಂಜೆ ಗಾಳಿ ಹದಗೆಡಲಿದೆ. ಬಾಗಿಲು ಅಂತರ ಮುಚ್ಚಿ ಮತ್ತು ಒಳಾಂಗಣ ರಕ್ಷಣೆ ಪ್ರಾರಂಭಿಸಿ.'
    },
    ta: {
      moveTitle: `முன்னால் புகை மண்டலம் (${alert.aqi} AQI)`,
      moveMsg: 'பசுமை வழித்தடத்தில் செல்லவும் மற்றும் N95 முகக்கவசத்தை இறுக்கமாக அணியவும்.',
      invTitle: `மாலை 7 மணி புகை எச்சரிக்கை (${alert.aqi} AQI)`,
      invMsg: 'மாலை காற்று தரம் குறைய வாய்ப்புள்ளது; கதவுகளை மூடி சமையல் exhaust இயக்கவும்.'
    },
    mr: {
      moveTitle: `पुढे स्मॉग हॉटस्पॉट (${alert.aqi} AQI)`,
      moveMsg: 'हिरव्या पर्यायी मार्गाने जा आणि N95 मास्क तपासा (~42% कमी PM2.5).',
      invTitle: `संध्याकाळी 7 थर्मल इन्व्हर्जन इशारा (${alert.aqi} AQI)`,
      invMsg: 'संध्याकाळी प्रदूषण वाढेल; दारे बंद करून ओल्या कापडाचा अडथळा लावा.'
    },
    bn: {
      moveTitle: `সামনে স্মগ হটস্পট (${alert.aqi} AQI)`,
      moveMsg: 'সবুজ বিকল্প রাস্তায় যান এবং N95 মাস্ক ঠিক করে পরুন (~৪২% কম PM2.5)।',
      invTitle: `সন্ধ্যা ৭টা থার্মাল ইনভার্সন সতর্কতা (${alert.aqi} AQI)`,
      invMsg: 'সন্ধ্যায় বাতাস খারাপ হতে পারে; দরজা-জানালা বন্ধ করে ঘরের সুরক্ষা নিন।'
    }
  };
  const m = map[lang];
  return isMove ? { title: m.moveTitle, msg: m.moveMsg } : { title: m.invTitle, msg: m.invMsg };
}
