import React, { useMemo, useState } from 'react'

const UI = {
  title: 'T\u1eeb \u0111i\u1ec3n Nh\u1eadt - Vi\u1ec7t IT',
  subtitle: 'Tra t\u1eeb, c\u00e2u v\u00e0 h\u1ed9i tho\u1ea1i trong m\u00f4i tr\u01b0\u1eddng c\u00f4ng ty Nh\u1eadt.',
  provider: 'Model',
  placeholder: '\u65e5\u672c, nihon, Nh\u1eadt B\u1ea3n',
  loading: '\u0110ang ph\u00e2n t\u00edch...',
  submit: 'Gi\u1ea3i th\u00edch',
  clear: 'X\u00f3a',
  emptyTitle: 'K\u1ebft qu\u1ea3 s\u1ebd hi\u1ec3n th\u1ecb \u1edf \u0111\u00e2y',
  emptyText: 'Nh\u1eadp m\u1ed9t t\u1eeb, c\u1ee5m t\u1eeb ho\u1eb7c c\u00e2u h\u1ed9i tho\u1ea1i \u0111\u1ec3 xem c\u00e1ch \u0111\u1ecdc, ngh\u0129a IT, v\u00ed d\u1ee5 m\u1eabu v\u00e0 v\u00ed d\u1ee5 th\u1ef1c t\u1ebf.',
  error: 'L\u1ed7i: '
}

const samples = [
  '\u5bfe\u5fdc',
  '\u5185\u5bb9\u78ba\u8a8d',
  '\u898b\u7a4d\u3082\u308c\u308b',
  '\u7d30\u304b\u304f\u5185\u5bb9\u78ba\u8a8d\u3057\u306a\u304c\u3089\u898b\u7a4d\u3082\u308c\u308b\u6642\u9593\u306a\u3093\u3066\u7121\u304b\u3063\u305f\u3067\u3059\u3082\u3093\u306d\u3002\n\u3068\u306b\u304b\u304f\u91cf\u304c\u3059\u3054\u304b\u3063\u305f\u306e\u3067\u3002\u3002\u3002'
]

function escapeHtml(value) {
  return value
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#039;')
}

function escapeRegExp(value) {
  return value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
}

function highlightTarget(html, target) {
  const cleanTarget = target.trim()
  if (!cleanTarget || cleanTarget.length > 40 || cleanTarget.includes('\n')) {
    return html
  }

  const escapedTarget = escapeHtml(cleanTarget)
  return html.replace(new RegExp(escapeRegExp(escapedTarget), 'g'), '<span class="jp-target">$&</span>')
}

function keepReadingBesideTarget(text, target) {
  const cleanTarget = target.trim()
  if (!cleanTarget) {
    return text
  }

  return text.replace(
    new RegExp(`^(${escapeRegExp(cleanTarget)})\\s*\\n\\s*(\\([^\\n]+\\))`),
    '$1 $2'
  )
}

function removeDuplicateKatakanaReadings(text) {
  return text.replace(/([\u30a0-\u30ff\u30fc]+)\s*\(\1\)/g, '$1')
}

function normalizePartOfSpeech(text) {
  const lines = text.split('\n')
  const meaningIndex = lines.findIndex(line => /^Nghia IT:|^Ngh\u0129a IT:/.test(line.trim()))
  const hasPartOfSpeech = lines.some(line => /^Loai tu:|^Lo\u1ea1i t\u1eeb:/.test(line.trim()))

  if (meaningIndex > 0 && hasPartOfSpeech) {
    return text
  }

  if (meaningIndex > 0) {
    const meaning = lines[meaningIndex]
    const suruPattern = /(\u0110\u00e2y l\u00e0 m\u1ed9t \u0111\u1ed9ng t\u1eeb \(khi d\u00f9ng v\u1edbi suru\) ho\u1eb7c danh t\u1eeb|Day la mot dong tu \(khi dung voi suru\) hoac danh tu)/
    if (suruPattern.test(meaning)) {
      lines[meaningIndex] = meaning
        .replace(suruPattern, '')
        .replace(/\s{2,}/g, ' ')
        .replace(/:\s*\./, ':')
        .trim()
      lines.splice(meaningIndex, 0, 'Lo\u1ea1i t\u1eeb: Danh \u0111\u1ed9ng t\u1eeb')
      return lines.join('\n')
    }
  }

  return text
}

function isSectionHeading(line) {
  return /^(B\u1ea3n d\u1ecbch \u0111o\u1ea1n h\u1ed9i tho\u1ea1i:|Ban dich doan hoi thoai:|Cach dung trong cong ty Nhat\/du an IT:|C\u00e1ch d\u00f9ng trong c\u00f4ng ty Nh\u1eadt\/d\u1ef1 \u00e1n IT:|Cum tu lien quan trong IT:|C\u1ee5m t\u1eeb li\u00ean quan trong IT:|V\u00ed d\u1ee5:|Vi du:|V\u00ed d\u1ee5 th\u1ef1c t\u1ebf:|Vi du thuc te:|Luu y khi dung:|L\u01b0u \u00fd khi d\u00f9ng:)$/u.test(line.trim())
}

function sectionEnd(lines, startIndex) {
  for (let i = startIndex + 1; i < lines.length; i += 1) {
    if (isSectionHeading(lines[i])) {
      return i
    }
  }
  return lines.length
}

function moveRealExampleBeforeModelExample(text) {
  const lines = text.split('\n')
  const modelIndex = lines.findIndex(line => /^(V\u00ed d\u1ee5:|Vi du:)$/u.test(line.trim()))
  const realIndex = lines.findIndex(line => /^(V\u00ed d\u1ee5 th\u1ef1c t\u1ebf:|Vi du thuc te:)$/u.test(line.trim()))

  if (modelIndex < 0 || realIndex < 0 || realIndex < modelIndex) {
    return text
  }

  const realEnd = sectionEnd(lines, realIndex)
  const modelEnd = sectionEnd(lines, modelIndex)
  const beforeModel = lines.slice(0, modelIndex)
  const modelBlock = lines.slice(modelIndex, modelEnd)
  const between = lines.slice(modelEnd, realIndex)
  const realBlock = lines.slice(realIndex, realEnd)
  const afterReal = lines.slice(realEnd)

  return [...beforeModel, ...realBlock, ...between, ...modelBlock, ...afterReal].join('\n')
}

function renderMarkdown(text, target) {
  const normalizedText = moveRealExampleBeforeModelExample(
    removeDuplicateKatakanaReadings(normalizePartOfSpeech(keepReadingBesideTarget(text, target)))
  )
  const html = highlightTarget(escapeHtml(normalizedText), target)
    .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
    .replace(/^### (.*)$/gm, '<h3>$1</h3>')
    .replace(/^## (.*)$/gm, '<h2>$1</h2>')
    .replace(/^# (.*)$/gm, '<h2>$1</h2>')
    .replace(/^(Loai tu:|Lo\u1ea1i t\u1eeb:)\s*(.*)$/gm, '<div class="pos-badge">$2</div>')
    .replace(/^(B\u1ea3n d\u1ecbch \u0111o\u1ea1n h\u1ed9i tho\u1ea1i:|Ban dich doan hoi thoai:)$/gm, '<h3 class="translation-heading">$1</h3>')
    .replace(/^(Nghia IT:.*|Ngh\u0129a IT:.*)$/gm, '<div class="meaning-line">$1</div>')
    .replace(/^(V\u00ed d\u1ee5 th\u1ef1c t\u1ebf:|Vi du thuc te:)$/gm, '<h3 class="real-example-heading">$1</h3>')
    .replace(/^(V\u00ed d\u1ee5:|Vi du:)$/gm, '<h3 class="model-example-heading">$1</h3>')
    .replace(/^(Cach dung trong cong ty Nhat\/du an IT:|C\u00e1ch d\u00f9ng trong c\u00f4ng ty Nh\u1eadt\/d\u1ef1 \u00e1n IT:|Cum tu lien quan trong IT:|C\u1ee5m t\u1eeb li\u00ean quan trong IT:|Luu y khi dung:|L\u01b0u \u00fd khi d\u00f9ng:)$/gm, '<h3>$1</h3>')
    .replace(/^\s*[-*]\s+(.*)$/gm, '<li>$1</li>')
    .replace(/^\s*\d+\.\s+(.*)$/gm, '<li>$1</li>')
    .replace(/\n{2,}/g, '</p><p>')
    .replace(/\n/g, '<br />')
    .replace(/(<li>.*?<\/li>)(<br \/>|$)/gs, '$1')

  return `<p>${html}</p>`.replace(/(?:<li>.*?<\/li>)+/gs, match => `<ul>${match}</ul>`)
}

export default function App() {
  const [prompt, setPrompt] = useState('')
  const [provider, setProvider] = useState('gemini')
  const [resp, setResp] = useState('')
  const [meta, setMeta] = useState(null)
  const [loading, setLoading] = useState(false)

  const renderedResponse = useMemo(() => renderMarkdown(resp, prompt), [resp, prompt])
  const characterCount = prompt.trim().length

  async function send() {
    if (!prompt.trim()) {
      return
    }

    setLoading(true)
    setResp('')
    setMeta(null)

    try {
      const response = await fetch('http://localhost:8080/api/ai', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json; charset=utf-8' },
        body: JSON.stringify({ prompt, provider })
      })

      const text = await response.text()
      if (!response.ok) {
        setResp(text)
        return
      }

      try {
        const data = JSON.parse(text)
        setResp(data.response ?? text)
        setMeta(data)
      } catch {
        setResp(text)
      }
    } catch (error) {
      setResp(UI.error + error.message)
    } finally {
      setLoading(false)
    }
  }

  return (
    <main className="page">
      <style>{`
        :root {
          color-scheme: light;
          font-family: Inter, Arial, "Noto Sans JP", "Yu Gothic", sans-serif;
        }

        * {
          box-sizing: border-box;
        }

        body {
          margin: 0;
        }

        .page {
          min-height: 100vh;
          background: #eef2f6;
          color: #172033;
        }

        .topbar {
          position: sticky;
          top: 0;
          z-index: 20;
          margin-left: 280px;
          border-bottom: 1px solid #e4e8ef;
          background: #ffffff;
        }

        .topbar-inner {
          display: flex;
          align-items: center;
          justify-content: space-between;
          gap: 18px;
          max-width: none;
          margin: 0;
          padding: 12px 24px;
        }

        .brand {
          display: flex;
          align-items: center;
          gap: 10px;
          min-width: 0;
        }

        .brand-mark {
          display: grid;
          place-items: center;
          width: 34px;
          height: 34px;
          border-radius: 9px;
          border: 1px solid #e0e7f2;
          background: #eff6ff;
          color: #1d6fd6;
          font: 900 18px/1 "Noto Sans JP", sans-serif;
        }

        .brand h1 {
          margin: 0;
          font-size: 21px;
          line-height: 1.15;
          letter-spacing: 0;
        }

        .brand p {
          display: none;
          margin: 4px 0 0;
          color: #66758a;
          font-size: 14px;
          line-height: 1.45;
        }

        .topbar-meta {
          display: flex;
          align-items: center;
          gap: 8px;
          flex-wrap: wrap;
          justify-content: flex-end;
        }

        .small-pill {
          border: 1px solid #d8e0eb;
          border-radius: 999px;
          background: #ffffff;
          color: #39475f;
          padding: 6px 10px;
          font-size: 13px;
          font-weight: 700;
          white-space: nowrap;
        }

        .sidebar {
          position: fixed;
          inset: 0 auto 0 0;
          z-index: 30;
          width: 280px;
          background: #1769c8;
          color: #ffffff;
          padding: 10px 14px 18px;
        }

        .sidebar-brand {
          display: flex;
          align-items: center;
          gap: 12px;
          height: 58px;
          margin-bottom: 12px;
        }

        .menu-button {
          display: grid;
          place-items: center;
          width: 44px;
          height: 44px;
          border-radius: 8px;
          background: rgba(255, 255, 255, 0.18);
          font-size: 24px;
          font-weight: 500;
        }

        .sidebar-logo {
          font-size: 30px;
          font-weight: 900;
          letter-spacing: 0;
        }

        .sidebar-logo span {
          display: inline-grid;
          place-items: center;
          width: 25px;
          height: 25px;
          margin: 0 1px;
          border-radius: 50%;
          background: #ffffff;
          color: #d71920;
          font-size: 17px;
        }

        .nav-list {
          display: grid;
          gap: 6px;
        }

        .nav-item {
          display: flex;
          align-items: center;
          gap: 12px;
          min-height: 48px;
          border-radius: 10px;
          padding: 0 14px;
          color: rgba(255, 255, 255, 0.92);
          font-size: 17px;
          font-weight: 800;
        }

        .nav-item.active {
          background: #ffffff;
          color: #1769c8;
        }

        .nav-icon {
          display: grid;
          place-items: center;
          width: 28px;
          height: 28px;
          border: 2px solid currentColor;
          border-radius: 7px;
          font-size: 15px;
          font-weight: 900;
          line-height: 1;
        }

        .nav-divider {
          height: 1px;
          margin: 8px 0;
          background: rgba(255, 255, 255, 0.18);
        }

        .workspace {
          display: grid;
          grid-template-columns: minmax(0, 1fr) 330px;
          gap: 20px;
          max-width: none;
          margin: 0 0 0 280px;
          padding: 14px 18px 30px;
        }

        .panel {
          border: 1px solid #dce3ed;
          border-radius: 16px;
          background: #ffffff;
          box-shadow: none;
        }

        .input-panel {
          grid-column: 1 / -1;
          align-self: auto;
          position: static;
        }

        .panel-header {
          display: none;
          padding: 18px 20px 0;
        }

        .panel-title {
          margin: 0;
          color: #172033;
          font-size: 18px;
          line-height: 1.35;
        }

        .panel-subtitle {
          margin: 6px 0 0;
          color: #69758a;
          font-size: 14px;
          line-height: 1.45;
        }

        .input-body {
          padding: 20px;
        }

        .field-row {
          display: flex;
          align-items: center;
          justify-content: space-between;
          gap: 12px;
          margin-bottom: 12px;
        }

        label {
          color: #3b465a;
          font-size: 13px;
          font-weight: 800;
        }

        select {
          min-width: 148px;
          height: 52px;
          border: 1px solid #cfd7e4;
          border-radius: 12px;
          background: #f8fafc;
          color: #1769c8;
          padding: 0 14px;
          font-size: 16px;
          font-weight: 800;
        }

        textarea {
          width: 100%;
          min-height: 58px;
          max-height: 180px;
          border: 1px solid #d6deea;
          border-radius: 14px;
          background: #ffffff;
          color: #0d1728;
          padding: 12px 16px;
          resize: vertical;
          font: 20px/1.55 "Noto Sans JP", "Yu Gothic", Arial, sans-serif;
          outline: none;
        }

        textarea:focus {
          border-color: #2563eb;
          box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.13);
          background: #ffffff;
        }

        .counter-row {
          display: none;
          justify-content: space-between;
          gap: 12px;
          margin-top: 8px;
          color: #718095;
          font-size: 12px;
        }

        .actions {
          display: flex;
          gap: 10px;
          margin-top: 12px;
        }

        button {
          height: 42px;
          border: 0;
          border-radius: 7px;
          padding: 0 16px;
          font-weight: 800;
          cursor: pointer;
        }

        .primary-button {
          flex: 0 0 180px;
          background: #2563eb;
          color: #ffffff;
        }

        .secondary-button {
          border: 1px solid #cfd7e4;
          background: #ffffff;
          color: #334155;
        }

        button:disabled {
          opacity: 0.62;
          cursor: wait;
        }

        .sample-list {
          display: flex;
          flex-wrap: wrap;
          gap: 8px;
          margin-top: 12px;
        }

        .sample-button {
          height: auto;
          min-height: 34px;
          border: 1px solid #dde3ec;
          background: #f8fafc;
          color: #2f3b51;
          padding: 6px 10px;
          font-size: 13px;
          font-weight: 800;
        }

        .result-panel {
          min-height: 590px;
        }

        .result-toolbar {
          display: flex;
          align-items: center;
          justify-content: space-between;
          gap: 12px;
          padding: 16px 20px;
          border-bottom: 1px solid #e3e8f0;
        }

        .result-toolbar h2 {
          margin: 0;
          font-size: 16px;
          line-height: 1.35;
        }

        .status-group {
          display: flex;
          gap: 8px;
          flex-wrap: wrap;
          justify-content: flex-end;
        }

        .status-pill {
          border: 1px solid #d8e0ea;
          border-radius: 999px;
          background: #f8fafc;
          color: #475569;
          padding: 5px 9px;
          font-size: 12px;
          font-weight: 800;
          white-space: nowrap;
        }

        .status-pill.cache {
          border-color: #b8dbc6;
          background: #eefaf3;
          color: #166534;
        }

        .status-pill.ai {
          border-color: #f2c5c7;
          background: #fff2f2;
          color: #a9141a;
        }

        .result-content {
          padding: 22px 24px 28px;
          font-size: 17px;
          line-height: 1.85;
        }

        .empty-state {
          display: grid;
          place-items: center;
          min-height: 500px;
          padding: 24px;
          text-align: center;
          color: #6b7689;
        }

        .side-card {
          align-self: start;
          min-height: 490px;
          overflow: hidden;
        }

        .side-card-header {
          padding: 20px 20px 12px;
          border-bottom: 1px solid #edf1f6;
        }

        .side-card-header h2 {
          margin: 0;
          font-size: 18px;
        }

        .tip-list {
          display: grid;
          gap: 0;
        }

        .tip-item {
          padding: 15px 20px;
          border-bottom: 1px solid #edf1f6;
          color: #334155;
          line-height: 1.55;
        }

        .tip-item strong {
          color: #1769c8;
        }

        .empty-state h3 {
          margin: 0 0 8px;
          color: #253145;
          font-size: 20px;
        }

        .empty-state p {
          max-width: 440px;
          margin: 0;
          line-height: 1.6;
        }

        .jp-target {
          color: #d71920;
          font-weight: 900;
        }

        .meaning-line {
          margin: 10px 0 18px;
          padding: 12px 14px;
          border-left: 4px solid #d71920;
          border-radius: 0 7px 7px 0;
          background: #fff4f4;
          color: #172033;
          font-weight: 800;
        }

        .pos-badge {
          display: inline-flex;
          align-items: center;
          margin: 12px 0 10px;
          padding: 4px 11px;
          border: 1px solid #cfd8e6;
          border-radius: 999px;
          background: #f7fafc;
          color: #152033;
          font-size: 14px;
          font-weight: 900;
          line-height: 1.5;
        }

        .result-content h2 {
          margin: 0 0 12px;
          font-size: 25px;
          line-height: 1.35;
          letter-spacing: 0;
        }

        .result-content h3 {
          margin: 22px 0 8px;
          padding-top: 6px;
          color: #273247;
          font-size: 17px;
          line-height: 1.4;
          letter-spacing: 0;
        }

        .result-content h3.model-example-heading {
          color: #16803a;
        }

        .result-content h3.real-example-heading {
          color: #0b72c9;
        }

        .result-content h3.translation-heading {
          color: #8a5a00;
        }

        .result-content ul {
          margin: 8px 0 0;
          padding-left: 22px;
        }

        .result-content li {
          margin: 7px 0;
        }

        .result-content p {
          margin: 0 0 12px;
        }

        @media (max-width: 900px) {
          .sidebar {
            display: none;
          }

          .topbar {
            margin-left: 0;
          }

          .topbar-inner {
            align-items: flex-start;
            flex-direction: column;
          }

          .workspace {
            grid-template-columns: 1fr;
            margin-left: 0;
          }

          .input-panel {
            position: static;
          }
        }

        @media (max-width: 560px) {
          .topbar-inner,
          .workspace {
            padding-left: 14px;
            padding-right: 14px;
          }

          .brand h1 {
            font-size: 19px;
          }

          .field-row,
          .result-toolbar {
            align-items: stretch;
            flex-direction: column;
          }

          textarea {
            min-height: 180px;
            font-size: 17px;
          }

          .actions {
            flex-direction: column;
          }

          .primary-button {
            flex: auto;
          }

          .result-content {
            padding: 18px 16px 22px;
            font-size: 16px;
          }
        }
      `}</style>

      <aside className="sidebar">
        <div className="sidebar-brand">
          <div className="menu-button">≡</div>
          <div className="sidebar-logo">m<span>あ</span>zii</div>
        </div>
        <nav className="nav-list">
          <div className="nav-item active"><span className="nav-icon">あ</span>Tra cứu</div>
          <div className="nav-item"><span className="nav-icon">本</span>Học tập</div>
          <div className="nav-item"><span className="nav-icon">A</span>Dịch</div>
          <div className="nav-item"><span className="nav-icon">✓</span>Thi thử</div>
          <div className="nav-item"><span className="nav-icon">人</span>Cộng đồng</div>
          <div className="nav-divider" />
          <div className="nav-item"><span className="nav-icon">読</span>Luyện đọc</div>
          <div className="nav-item"><span className="nav-icon">会</span>Hội thoại</div>
          <div className="nav-item"><span className="nav-icon">辞</span>Từ điển mở</div>
          <div className="nav-divider" />
          <div className="nav-item"><span className="nav-icon">⚙</span>Cài đặt</div>
        </nav>
      </aside>

      <header className="topbar">
        <div className="topbar-inner">
          <div className="brand">
            <div className="brand-mark">日</div>
            <div>
              <h1>Tra cứu</h1>
              <p>{UI.subtitle}</p>
            </div>
          </div>
          <div className="topbar-meta">
            <span className="small-pill">Tra cứu IT</span>
            <span className="small-pill">Nhật - Việt</span>
            <span className="small-pill">Lưu kết quả</span>
          </div>
        </div>
      </header>

      <div className="workspace">
        <section className="panel input-panel">
          <div className="input-body">
            <div className="field-row">
              <textarea
                value={prompt}
                onChange={e => setPrompt(e.target.value)}
                placeholder={UI.placeholder}
              />
              <select id="provider" value={provider} onChange={e => setProvider(e.target.value)}>
                <option value="gemini">Gemini</option>
                <option value="openai">OpenAI</option>
              </select>
            </div>

            <div className="counter-row">
              <span>{characterCount} ký tự</span>
              <span>{prompt.includes('\n') ? 'Đoạn hội thoại' : 'Từ hoặc câu ngắn'}</span>
            </div>

            <div className="actions">
              <button className="primary-button" onClick={send} disabled={loading || !prompt.trim()}>
                {loading ? UI.loading : UI.submit}
              </button>
              <button className="secondary-button" onClick={() => { setPrompt(''); setResp(''); setMeta(null) }} disabled={loading}>
                {UI.clear}
              </button>
            </div>

            <div className="sample-list">
              {samples.map(sample => (
                <button
                  className="sample-button"
                  key={sample}
                  type="button"
                  onClick={() => setPrompt(sample)}
                >
                  {sample.includes('\n') ? 'Mẫu hội thoại' : sample}
                </button>
              ))}
            </div>
          </div>
        </section>

        <section className="panel result-panel">
          <div className="result-toolbar">
            <h2>Kết quả tra cứu</h2>
            {meta && (
              <div className="status-group">
                <span className={`status-pill ${meta.fromCache ? 'cache' : 'ai'}`}>
                  {meta.fromCache ? 'Database cache' : 'AI generated'}
                </span>
                <span className="status-pill">{meta.provider}</span>
                {typeof meta.hitCount === 'number' && <span className="status-pill">Hits {meta.hitCount}</span>}
              </div>
            )}
          </div>

          {resp ? (
            <div className="result-content" dangerouslySetInnerHTML={{ __html: renderedResponse }} />
          ) : (
            <div className="empty-state">
              <div>
                <h3>{UI.emptyTitle}</h3>
                <p>{UI.emptyText}</p>
              </div>
            </div>
          )}
        </section>

        <aside className="panel side-card">
          <div className="side-card-header">
            <h2>Gợi ý học nhanh</h2>
          </div>
          <div className="tip-list">
            <div className="tip-item"><strong>Ví dụ thực tế</strong><br />Các câu bạn nhập sẽ được lưu lại để hiện khi tra từ liên quan.</div>
            <div className="tip-item"><strong>Cache DB</strong><br />Từ hoặc câu đã có trong database sẽ không gọi AI lần nữa.</div>
            <div className="tip-item"><strong>Ngữ cảnh IT</strong><br />Kết quả ưu tiên ticket, bug, spec, meeting, estimate và support.</div>
            <div className="tip-item"><strong>Mẫu nhanh</strong><br />Dùng các nút bên dưới ô tra cứu để kiểm tra giao diện và dữ liệu mẫu.</div>
          </div>
        </aside>
      </div>
    </main>
  )
}
