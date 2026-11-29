import React, { useEffect, useMemo, useState } from "react";
import { createRoot } from "react-dom/client";
import { TabBar, Switch } from "glisse";
import "./style.css";

const t = (ru, en, isRu) => isRu ? ru : en;
const icons = {
  home: <svg viewBox="0 0 24 24"><path d="m3 10 9-7 9 7v10a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z"/></svg>,
  backups: <svg viewBox="0 0 24 24"><path d="M4 8h16v12H4zM4 8l8 6 8-6M8 4h8"/></svg>,
  settings: <svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="3"/><path d="m19.4 15 .1.1 1.4 1.1-1.4 2.4-1.7-.7a8 8 0 0 1-1.5.9l-.3 1.8h-2.8l-.3-1.8a8 8 0 0 1-1.5-.9l-1.7.7-1.4-2.4 1.4-1.1a7 7 0 0 1 0-1.8l-1.4-1.1 1.4-2.4 1.7.7a8 8 0 0 1 1.5-.9l.3-1.8h2.8l.3 1.8a8 8 0 0 1 1.5.9l1.7-.7 1.4 2.4-1.4 1.1a7 7 0 0 1 0 1.8z"/></svg>,
  about: <svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="9"/><path d="M12 11v5m0-8h.01"/></svg>,
  file: <svg viewBox="0 0 24 24"><path d="M6 3h8l4 4v14H6zM14 3v5h5M9 13h6m-6 4h6"/></svg>,
  arrow: <svg viewBox="0 0 24 24"><path d="M5 12h14m-6-6 6 6-6 6"/></svg>
};

function App() {
  const initialRu = window.SRML?.isRussian?.() ?? false;
  const [tab, setTab] = useState("home");
  const [ru, setRu] = useState(initialRu);
  const [dark, setDark] = useState(window.SRML?.isDarkTheme?.() ?? true);
  const [status, setStatus] = useState("checking");
  const [backups, setBackups] = useState([]);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState("");

  useEffect(() => {
    document.documentElement.dataset.theme = dark ? "dark" : "light";
  }, [dark]);

  useEffect(() => {
    const refresh = () => {
      if (!window.SRML) return setStatus("unavailable");
      const value = window.SRML.getShizukuStatus();
      setStatus(value);
    };
    refresh();
    const id = setInterval(refresh, 1500);
    return () => clearInterval(id);
  }, []);

  useEffect(() => {
    if (tab === "backups") loadBackups();
  }, [tab]);

  const items = useMemo(() => [
    { value: "home", label: t("Главная", "Home", ru), icon: icons.home },
    { value: "backups", label: t("Копии", "Backups", ru), icon: icons.backups },
    { value: "settings", label: t("Настройки", "Settings", ru), icon: icons.settings },
    { value: "about", label: t("О приложении", "About", ru), icon: icons.about }
  ], [ru]);

  function loadBackups() {
    if (!window.SRML) return;
    try {
      const result = JSON.parse(window.SRML.listBackups());
      setBackups(Array.isArray(result) ? result : []);
      setNotice("");
    } catch (e) {
      setBackups([]);
      setNotice(String(e?.message || e));
    }
  }

  function connect() {
    if (window.SRML) window.SRML.requestShizuku();
    setTimeout(() => setStatus(window.SRML?.getShizukuStatus?.() || "unavailable"), 500);
  }

  function openEditor() {
    if (!window.SRML) return;
    if (window.SRML.getShizukuStatus() !== "connected") {
      connect();
      return;
    }
    window.SRML.openSaveEditor();
  }

  function toggleTheme(value) {
    setDark(value);
    window.SRML?.setDarkTheme?.(value);
  }

  function changeLanguage(value) {
    setRu(value);
    window.SRML?.setRussian?.(value);
  }

  function restoreBackup(path) {
    if (!window.SRML || busy) return;
    if (!window.confirm(t("Восстановить выбранную копию? Текущий файл при конфликте будет сохранён отдельно.", "Restore this backup? An existing file will be preserved if there is a conflict." , ru))) return;
    setBusy(true);
    try {
      const result = window.SRML.restoreBackup(path);
      setNotice(result || t("Копия восстановлена.", "Backup restored.", ru));
      loadBackups();
    } catch (e) {
      setNotice(String(e?.message || e));
    } finally { setBusy(false); }
  }

  function clearBackups() {
    if (!window.SRML || busy) return;
    if (!window.confirm(t("Удалить все резервные копии? Это действие нельзя отменить.", "Delete all backups? This cannot be undone.", ru))) return;
    setBusy(true);
    try {
      const result = window.SRML.clearBackups();
      setBackups([]);
      setNotice(result || t("Папка резервных копий очищена.", "Backup folder cleared.", ru));
    } catch (e) { setNotice(String(e?.message || e)); }
    finally { setBusy(false); }
  }

  return <main className="app-shell">
    <div className="ambient ambient-one" /><div className="ambient ambient-two" />
    <header className="top-header">
      <div className="brand-mark">SR</div>
      <div className="brand-copy"><strong>SRML Game Tools</strong><span>{t("Инструменты Slime Rancher Mobile", "Slime Rancher Mobile toolkit", ru)}</span></div>
      <div className={"connection-dot " + (status === "connected" ? "online" : "")} />
    </header>

    <section className="screen" key={tab}>
      {tab === "home" && <div className="screen-content">
        <div className="page-heading"><span className="eyebrow">SRML MOBILE</span><h1>{t("Инструменты игры", "Game Tools", ru)}</h1><p>{t("Управление сохранениями и игровыми данными.", "Manage your saves and game data.", ru)}</p></div>
        <div className="glass-card hero-card">
          <div className="card-icon pink">{icons.file}</div>
          <div className="card-copy"><h2>SRML Save Editor</h2><p>{t("Просматривай миры и редактируй поддерживаемые данные сохранения, инвентарь и параметры игрока.", "Browse your worlds and edit supported save data, inventory and player values.", ru)}</p></div>
          <button className="primary-button" onClick={openEditor}>{t("Открыть редактор", "Open Save Editor", ru)} {icons.arrow}</button>
        </div>
        <div className="glass-card status-card">
          <div className="status-copy"><span className="eyebrow">{t("ПОДКЛЮЧЕНИЕ", "CONNECTION", ru)}</span><strong>{status === "connected" ? t("Shizuku подключён", "Shizuku connected", ru) : status === "permission" ? t("Требуется разрешение", "Permission required", ru) : t("Shizuku не подключён", "Shizuku not connected", ru)}</strong><small>{t("Нужно для доступа к сохранениям игры.", "Required to access game saves.", ru)}</small></div>
          {status !== "connected" && <button className="secondary-button" onClick={connect}>{t("Подключить", "Connect", ru)}</button>}
          {status === "connected" && <span className="check-mark">✓</span>}
        </div>
      </div>}

      {tab === "backups" && <div className="screen-content">
        <div className="page-heading"><span className="eyebrow">SAVE SAFETY</span><h1>{t("Резервные копии", "Backups", ru)}</h1><p>{t("Восстановление ранее сохранённых копий миров.", "Restore previously backed up worlds.", ru)}</p></div>
        {notice && <div className="notice">{notice}</div>}
        {status !== "connected" ? <div className="glass-card empty-card"><h2>{t("Нужно подключить Shizuku", "Shizuku connection required", ru)}</h2><p>{t("Подключи Shizuku, чтобы просмотреть резервные копии.", "Connect Shizuku to view your backups.", ru)}</p><button className="primary-button" onClick={connect}>{t("Подключить Shizuku", "Connect Shizuku", ru)}</button></div> :
          <><button className="danger-button" onClick={clearBackups} disabled={busy || backups.length === 0}>{t("Очистить папку Backup", "Clear backup folder", ru)}</button>
          {backups.length === 0 ? <div className="glass-card empty-card"><h2>{t("Пока нет копий", "No backups yet", ru)}</h2><p>{t("Резервные копии появятся здесь после редактирования сохранений.", "Backups will appear here after you edit a save.", ru)}</p></div> :
            backups.map((item, index) => <div className="glass-card backup-card" key={item.path || index}><div className="backup-meta"><strong>{item.originalName || item.name || "Save backup"}</strong><span>{item.stamp || ""}</span></div><button className="secondary-button" disabled={busy} onClick={() => restoreBackup(item.path)}>{t("Восстановить", "Restore", ru)}</button></div>)}</>}
      </div>}

      {tab === "settings" && <div className="screen-content">
        <div className="page-heading"><span className="eyebrow">PREFERENCES</span><h1>{t("Настройки", "Settings", ru)}</h1><p>{t("Настрой внешний вид приложения.", "Adjust the app appearance.", ru)}</p></div>
        <div className="glass-card setting-row"><div><strong>{t("Тёмная тема", "Dark theme", ru)}</strong><small>{t("Использовать тёмное оформление.", "Use the dark appearance.", ru)}</small></div><Switch aria-label="Dark theme" checked={dark} onCheckedChange={toggleTheme} /></div>
        <div className="glass-card setting-row language-row"><div><strong>{t("Язык", "Language", ru)}</strong><small>{t("Язык интерфейса приложения.", "App interface language.", ru)}</small></div><div className="language-switch"><button className={!ru ? "selected" : ""} onClick={() => changeLanguage(false)}>EN</button><button className={ru ? "selected" : ""} onClick={() => changeLanguage(true)}>RU</button></div></div>
        <div className="glass-card info-card"><span className="eyebrow">BACKUP SAFETY</span><p>{t("Резервная копия создаётся только по твоему выбору перед редактированием. Исходное сохранение остаётся в папке игры.", "A backup is created only when you choose it before editing. The original save stays in the game folder.", ru)}</p></div>
      </div>}

      {tab === "about" && <div className="screen-content">
        <div className="page-heading"><span className="eyebrow">PROJECT</span><h1>{t("О приложении", "About", ru)}</h1></div>
        <div className="glass-card about-card"><div className="about-logo">SR</div><h2>SRML Game Tools</h2><span className="version">Version 0.1</span><p>{t("Набор инструментов для Slime Rancher Mobile: редактирование поддерживаемых данных миров и управление резервными копиями.", "An Android toolkit for Slime Rancher Mobile. Edit supported world save data and manage backups.", ru)}</p></div>
        <div className="glass-card info-card"><strong>{t("Авторы и благодарности", "Authors & credits", ru)}</strong><p>forzamanagment-arch<br/>Development assistance: ChatGPT (OpenAI).<br/>Slime Rancher is developed by Monomi Park.</p></div>
        <div className="glass-card info-card"><strong>{t("Как это работает", "How it works", ru)}</strong><p>{t("Приложение использует Shizuku для доступа к сохранениям. Перед редактированием можно создать резервную копию. Игра должна быть закрыта.", "The app uses Shizuku to access saves. You can create a backup before editing. Close the game before editing saves.", ru)}</p></div>
      </div>}
    </section>

    <div className="tabbar-wrap"><TabBar aria-label="SRML Game Tools" items={items} value={tab} onValueChange={setTab} /></div>
  </main>;
}

createRoot(document.getElementById("root")).render(<App />);
