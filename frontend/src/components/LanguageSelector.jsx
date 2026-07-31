import { LanguageProvider, useLanguage } from "../i18n/LanguageContext.jsx";

function LanguageSelectorInner() {
  const { lang, setLang } = useLanguage();

  const handleChange = (event) => {
    const value = event.target.value;
    setLang(value);
    if (typeof document !== "undefined") {
      document.documentElement.lang = value;
    }
  };

  return (
    <select className="lang-select" aria-label="Language" value={lang} onChange={handleChange}>
      <option value="es">ES</option>
      <option value="en">EN</option>
    </select>
  );
}

export default function LanguageSelector() {
  // Island aislada en el header: se envuelve a sí misma (sin initialLang)
  // para leer el idioma guardado en localStorage y sincronizarse por evento global.
  return (
    <LanguageProvider>
      <LanguageSelectorInner />
    </LanguageProvider>
  );
}
