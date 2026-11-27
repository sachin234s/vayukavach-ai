import { Language } from '../types';

export interface LanguageOption {
  code: Language;
  shortLabel: string;
  nativeName: string;
  speechLang: string;
}

export interface UiDictionary {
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

export type RegionalLanguage = Exclude<Language, 'en' | 'hi'>;

export const SUPPORTED_LANGUAGES: LanguageOption[] = [
  { code: 'en', shortLabel: 'EN', nativeName: 'English', speechLang: 'en-IN' },
  { code: 'hi', shortLabel: 'हिं', nativeName: 'हिन्दी', speechLang: 'hi-IN' },
  { code: 'kn', shortLabel: 'ಕನ್', nativeName: 'ಕನ್ನಡ', speechLang: 'kn-IN' },
  { code: 'ta', shortLabel: 'தமி', nativeName: 'தமிழ்', speechLang: 'ta-IN' },
  { code: 'mr', shortLabel: 'मरा', nativeName: 'मराठी', speechLang: 'mr-IN' },
  { code: 'bn', shortLabel: 'বাং', nativeName: 'বাংলা', speechLang: 'bn-IN' }
];

export const UI_STRINGS: Record<Language, UiDictionary> = {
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

export const CATEGORY_MAP: Record<string, Record<Language, string>> = {
  Good: { en: 'Good', hi: 'अच्छा', kn: 'ಉತ್ತಮ', ta: 'நல்லது', mr: 'चांगली', bn: 'ভালো' },
  Satisfactory: {
    en: 'Satisfactory',
    hi: 'संतोषजनक',
    kn: 'ತೃಪ್ತಿಕರ',
    ta: 'திருப்திகரம்',
    mr: 'समाधानकारक',
    bn: 'সন্তোষজনক'
  },
  'Moderately Polluted': {
    en: 'Moderately Polluted',
    hi: 'मध्यम प्रदूषित',
    kn: 'ಮಧ್ಯಮ ಮಾಲಿನ್ಯ',
    ta: 'மிதமான மாசு',
    mr: 'मध्यम प्रदूषित',
    bn: 'মাঝারি দূষিত'
  },
  Poor: { en: 'Poor', hi: 'खराब', kn: 'ಕಳಪೆ', ta: 'மோசம்', mr: 'वाईट', bn: 'খারাপ' },
  'Very Poor': {
    en: 'Very Poor',
    hi: 'बहुत खराब',
    kn: 'ಅತ್ಯಂತ ಕಳಪೆ',
    ta: 'மிக மோசம்',
    mr: 'अत्यंत वाईट',
    bn: 'খুব খারাপ'
  },
  Severe: {
    en: 'Severe',
    hi: 'गंभीर',
    kn: 'ತೀವ್ರ ಗಂಭೀರ',
    ta: 'கடுமை',
    mr: 'गंभीर',
    bn: 'তীব্র বিপজ্জনক'
  }
};

export const WEATHER_CONDITIONS: Record<string, Record<Language, string>> = {
  'Severe Urban Smog': {
    en: 'Severe Urban Smog',
    hi: 'घना स्मॉग',
    kn: 'ತೀವ್ರ ನಗರ ಸ್ಮಾಗ್',
    ta: 'கடும் நகரப் புகைமூட்டம்',
    mr: 'तीव्र नागरी स्मॉग',
    bn: 'তীব্র শহুরে ধোঁয়াশা'
  },
  'Haze & Smog': {
    en: 'Haze & Smog',
    hi: 'धुंध और स्मॉग',
    kn: 'ಮಂಜು ಮತ್ತು ಸ್ಮಾಗ್',
    ta: 'பனி & புகைமூட்டம்',
    mr: 'धुके आणि स्मॉग',
    bn: 'কুয়াশা ও ধোঁয়াশা'
  },
  'Dense Winter Smog': {
    en: 'Dense Winter Smog',
    hi: 'घना सर्दी का स्मॉग',
    kn: 'ದಟ್ಟ ಚಳಿಗಾಲದ ಸ್ಮಾಗ್',
    ta: 'அடர் குளிர் புகைமூட்டம்',
    mr: 'दाट हिवाळी स्मॉग',
    bn: 'ঘন শীতকালীন ধোঁয়াশা'
  },
  'Thermal Haze': {
    en: 'Thermal Haze',
    hi: 'सर्द धुंध',
    kn: 'ತಾಪಮಾನ ಮಂಜು',
    ta: 'வெப்பப் புகைப்படலம்',
    mr: 'थर्मल धुके',
    bn: 'তাপীয় কুয়াশা'
  },
  'Pleasant Breeze': {
    en: 'Pleasant Breeze',
    hi: 'सुहावनी हवा',
    kn: 'ಆಹ್ಲಾದಕರ ಗಾಳಿ',
    ta: 'இதமான தென்றல்',
    mr: 'आल्हाददायक वारा',
    bn: 'মনোরম বাতাস'
  },
  'Coastal Haze': {
    en: 'Coastal Haze',
    hi: 'तटीय धुंध',
    kn: 'ಕರಾವಳಿ ಮಂಜು',
    ta: 'கடற்கரைப் பனி',
    mr: 'किनारी धुके',
    bn: 'উপকূলীয় কুয়াশা'
  },
  'Evening Mist & Smog': {
    en: 'Evening Mist & Smog',
    hi: 'शाम की धुंध और स्मॉग',
    kn: 'ಸಂಜೆ ಮಂಜು ಮತ್ತು ಸ್ಮಾಗ್',
    ta: 'மாலை பனி & புகை',
    mr: 'संध्याकाळचे धुके',
    bn: 'সন্ধ্যার কুয়াশা ও ধোঁয়াশা'
  },
  'Crisp Winter Sun': {
    en: 'Crisp Winter Sun',
    hi: 'हल्की सर्द धूप',
    kn: 'ಚಳಿಗಾಲದ ಬಿಸಿಲು',
    ta: 'குளிர்கால வெயில்',
    mr: 'हिवाळी ऊन',
    bn: 'শীতের রোদ'
  },
  'Clear Sky': {
    en: 'Clear Sky',
    hi: 'साफ़ आसमान',
    kn: 'ಸ್ಪಷ್ಟ ಆಕಾಶ',
    ta: 'தெளிவான வானம்',
    mr: 'स्वच्छ आकाश',
    bn: 'পরিষ্কার আকাশ'
  },
  'Partly Cloudy': {
    en: 'Partly Cloudy',
    hi: 'आंशिक बादल',
    kn: 'ಭಾಗಶಃ ಮೋಡ',
    ta: 'பகுதி மேகமூட்டம்',
    mr: 'अंशतः ढगाळ',
    bn: 'আংশিক মেঘলা'
  }
};

export const ACTION_BY_CATEGORY: Record<
  string,
  Record<RegionalLanguage, { title: string; desc: string }>
> = {
  INDOOR_SHIELD: {
    kn: {
      title: 'ಬಾಗಿಲು ಕೆಳಗೆ ಒದ್ದೆ ಬಟ್ಟೆ + ಹಬೆ ತೆಗೆದುಕೊಳ್ಳಿ',
      desc: 'ಬಾಗಿಲು ಅಂತರದಲ್ಲಿ ಒದ್ದೆ ಬಟ್ಟೆ ಇಟ್ಟು ಹಿರಿಯರನ್ನು ಒಳಗೆ ಇರಿಸಿ; ಗಂಟಲು ಆರಾಮಕ್ಕೆ 5 ನಿಮಿಷ ಹಬೆ ತೆಗೆದುಕೊಳ್ಳಿ.'
    },
    ta: {
      title: 'கதவு இடைவெளியில் ஈரத் துணி + நீராவி பிடிக்கவும்',
      desc: 'சூரிய உதயம்/மாலை நேரத்தில் கதவுகளை ஈரத் துணியால் மூடி உள்ளே இருக்கவும்.'
    },
    mr: {
      title: 'दाराखाली ओले कापड ठेवा व घरात राहा',
      desc: 'मुख्य दाराच्या फटीत ओले कापड ठेवा आणि सकाळी 11:30 पूर्वी बाहेर जाणे टाळा.'
    },
    bn: {
      title: 'দরজার নিচে ভেজা কাপড় দিন ও ঘরে থাকুন',
      desc: 'সন্ধ্যা ও ভোরে দরজার ফাঁকে ভেজা কাপড় রাখুন এবং প্রবীণদের ঘরে রাখুন।'
    }
  },
  COMMUTE_SWITCH: {
    kn: {
      title: 'ಸ್ಕೂಟರ್ ಬದಲು AC ಮೆಟ್ರೋ + N95 ಮಾಸ್ಕ್ ಬಳಸಿ',
      desc: 'ಟ್ರಾಫಿಕ್ ಹೊಗೆಯಿಂದ ತಪ್ಪಿಸಿಕೊಳ್ಳಲು AC ಮೆಟ್ರೋ ಆಯ್ಕೆಮಾಡಿ ಮತ್ತು N95 ಮಾಸ್ಕ್ ಮೂಗಿನ ಕ್ಲಿಪ್ ಸರಿಪಡಿಸಿ.'
    },
    ta: {
      title: 'இருசக்கர வாகனத்திற்கு பதில் AC மெட்ரோ + N95',
      desc: 'போக்குவரத்து புகையை தவிர்க்க AC மெட்ரோவில் செல்லவும்; N95 முகக்கவசம் இறுக்கமாக அணியவும்.'
    },
    mr: {
      title: 'दुचाकीऐवजी AC मेट्रो व N95 मास्क वापरा',
      desc: 'ट्रॅफिक धुरापासून वाचण्यासाठी AC मेट्रो निवडा आणि N95 नाकावर घट्ट बसवा.'
    },
    bn: {
      title: 'স্কুটারের বদলে এসি মেট্রো ও N95 মাস্ক নিন',
      desc: 'রাস্তার ধোঁয়া এড়াতে এসি মেট্রো ব্যবহার করুন এবং N95 নাকের ক্লিপ চেক করুন।'
    }
  },
  HOUSEHOLD_HYGIENE: {
    kn: {
      title: 'ಒಣ ಪೊರಕೆ ಬದಲು ಒದ್ದೆ ಒರೆಸಿ + ಒಗ್ಗರಣೆ ಎಕ್ಸಾಸ್ಟ್',
      desc: 'ಧೂಳು ಹಾರದಂತೆ ನೆಲವನ್ನು ಒದ್ದೆ ಬಟ್ಟೆಯಿಂದ ಒರೆಸಿ ಮತ್ತು ಅಡುಗೆ ಒಗ್ಗರಣೆ ಸಮಯದಲ್ಲಿ ಎಕ್ಸಾಸ್ಟ್ ಫ್ಯಾನ್ ಚಾಲೂ ಇಡಿ.'
    },
    ta: {
      title: 'உலர் துடைப்புக்கு பதில் ஈரத் துடைப்பு + Exhaust',
      desc: 'தூசி பறக்காமல் இருக்க ஈரத் துடைப்பு செய்யவும்; சமையல் தாளிப்பின் போது exhaust fan இயக்கவும்.'
    },
    mr: {
      title: 'कोरड्या झाडूपेक्षा ओले पुसणे + स्वयंपाकघर एक्झॉस्ट',
      desc: 'धूळ उडू नये म्हणून ओल्या फडक्याने फरशी पुसा आणि फोडणीच्या वेळी एक्झॉस्ट फॅन सुरू ठेवा.'
    },
    bn: {
      title: 'শুকনো ঝাড়ুর বদলে ভেজা মোছা ও রান্নাঘরে এগজস্ট',
      desc: 'ধুলা না ওড়াতে ভেজা কাপড়ে ঘর মুছুন এবং ফোড়নের সময় কিচেন এগজস্ট চালু রাখুন।'
    }
  },
  REROUTE_MASK: {
    kn: {
      title: 'ಹಸಿರು ಮಾರ್ಗಕ್ಕೆ ಬದಲಿಸಿ + N95 ಮಾಸ್ಕ್ ಪರಿಶೀಲಿಸಿ',
      desc: 'ಮುಂದೆ ತೀವ್ರ ಸ್ಮಾಗ್ ವಲಯವಿದೆ; ಪರ್ಯಾಯ ಹಸಿರು ಮಾರ್ಗದ ಮೂಲಕ ತೆರಳಿ.'
    },
    ta: {
      title: 'பசுமை வழித்தடத்திற்கு மாறவும் + N95 சோதனை',
      desc: 'முன்னால் அதிக மாசு மண்டலம் உள்ளது; மாற்று பசுமை வழியில் செல்லவும்.'
    },
    mr: {
      title: 'ग्रीन कॉरिडॉरने जा + N95 मास्क तपासा',
      desc: 'पुढे जास्त प्रदूषण आहे; पर्यायी हिरव्या मार्गाचा वापर करा.'
    },
    bn: {
      title: 'সবুজ পথ বেছে নিন + N95 মাস্ক পরীক্ষা করুন',
      desc: 'সামনে তীব্র ধোঁয়াশা জোন; বিকল্প সবুজ রাস্তা দিয়ে যান।'
    }
  }
};
