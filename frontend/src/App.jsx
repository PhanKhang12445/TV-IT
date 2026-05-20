import React, { useState } from 'react'

export default function App() {
  const [prompt, setPrompt] = useState('Xin chào AI')
  const [provider, setProvider] = useState('openai')
  const [resp, setResp] = useState('')
  const [loading, setLoading] = useState(false)

  async function send() {
    setLoading(true)
    setResp('')

    try {
      const response = await fetch('http://localhost:8080/api/ai', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ prompt, provider })
      })

      const text = await response.text()
      setResp(text)
    } catch (error) {
      setResp('Lỗi: ' + error.message)
    } finally {
      setLoading(false)
    }
  }

  return (
    <div style={{ padding: 20, fontFamily: 'Arial, sans-serif' }}>
      <h2>React + Spring Boot + PostgreSQL + AI</h2>
      <div style={{ marginBottom: 12 }}>
        <label>
          Nhà cung cấp AI:&nbsp;
          <select value={provider} onChange={e => setProvider(e.target.value)}>
            <option value="openai">OpenAI</option>
            <option value="gemini">Gemini</option>
          </select>
        </label>
      </div>
      <textarea
        value={prompt}
        onChange={e => setPrompt(e.target.value)}
        rows={6}
        cols={60}
        style={{ width: '100%', fontFamily: 'inherit' }}
      />
      <div style={{ marginTop: 12 }}>
        <button onClick={send} disabled={loading}>
          {loading ? 'Đang gửi...' : 'Gửi'}
        </button>
      </div>
      <pre style={{ whiteSpace: 'pre-wrap', marginTop: 16, background: '#f7f7f7', padding: 12, borderRadius: 6 }}>
        {resp}
      </pre>
    </div>
  )
}
