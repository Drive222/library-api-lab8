import { useEffect, useMemo, useState } from 'react'

const TOKEN_KEY = 'library_access_token'

function decodePayload(token) {
  try {
    const part = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
    return JSON.parse(decodeURIComponent(escape(atob(part))))
  } catch { return {} }
}

async function api(path, { token, ...options } = {}) {
  const headers = { ...(options.body ? { 'Content-Type': 'application/json' } : {}), ...options.headers }
  if (token) headers.Authorization = `Bearer ${token}`
  const response = await fetch(path, { ...options, headers })
  if (response.status === 204) return null
  const type = response.headers.get('content-type') || ''
  const data = type.includes('application/json') ? await response.json() : await response.text()
  if (!response.ok) throw new Error(data?.detail || data?.message || data?.error || data || `Ошибка ${response.status}`)
  return data
}

function Cover({ isbn, title, large = false }) {
  const [source, setSource] = useState(0)
  const [detailsUrl, setDetailsUrl] = useState('')
  const [detailsChecked, setDetailsChecked] = useState(false)

  useEffect(() => {
    setSource(0)
    setDetailsUrl('')
    setDetailsChecked(false)
  }, [isbn, large])

  const encodedIsbn = encodeURIComponent(isbn)
  const localUrl = `/api/books/${encodedIsbn}/cover${large ? '' : '?size=small'}`
  const openLibraryIsbnUrl = `https://covers.openlibrary.org/b/isbn/${encodedIsbn}-${large ? 'L' : 'S'}.jpg?default=false`

  async function tryNextSource() {
    if (source === 0) {
      setSource(1)
      return
    }

    if (source === 1 && !detailsChecked) {
      setDetailsChecked(true)
      try {
        const response = await fetch(`/api/books/${encodedIsbn}/details`)
        if (response.ok) {
          const details = await response.json()
          if (details.coverUrl) {
            setDetailsUrl(details.coverUrl)
            setSource(2)
            return
          }
        }
      } catch {
        // Если Open Library не нашёл книгу, просто показываем заглушку.
      }
    }

    setSource(3)
  }

  function handleImageLoad(event) {
    // Иногда вместо обложки приходит прозрачный пиксель — тогда пробуем cover ID.
    if (source === 1 && event.currentTarget.naturalWidth <= 1) {
      tryNextSource()
    }
  }

  const src = source === 0 ? localUrl : source === 1 ? openLibraryIsbnUrl : detailsUrl
  return <div className={`cover ${large ? 'cover-large' : ''}`}>
    {source < 3
      ? <img key={`${isbn}-${source}`} src={src} alt={`Обложка книги ${title}`} loading={large ? 'eager' : 'lazy'} onLoad={handleImageLoad} onError={tryNextSource} />
      : <div className="cover-placeholder"><span>▤</span><small>Нет обложки</small></div>}
  </div>
}

function Login({ onLogin }) {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  async function submit(e) {
    e.preventDefault(); setError(''); setBusy(true)
    try {
      const result = await api('/api/auth/login', { method: 'POST', body: JSON.stringify({ username, password }) })
      onLogin(result.accessToken)
    } catch (err) { setError(err.message) } finally { setBusy(false) }
  }
  return <main className="login-shell">
    <div className="login-card">
      <div className="brand-mark">L</div>
      <p className="eyebrow">LIBRARY MANAGEMENT</p>
      <h1>Вход в библиотеку</h1>
      <p className="muted">Войдите с учётной записью существующего пользователя.</p>
      <form onSubmit={submit} className="form-stack">
        <label>Логин<input value={username} onChange={e=>setUsername(e.target.value)} autoComplete="username" required /></label>
        <label>Пароль<input type="password" value={password} onChange={e=>setPassword(e.target.value)} autoComplete="current-password" required /></label>
        {error && <div className="alert error">{error}</div>}
        <button className="primary wide" disabled={busy}>{busy ? 'Входим…' : 'Войти'}</button>
      </form>
      <p className="login-foot">Отдельное React-приложение · API Spring Boot</p>
    </div>
  </main>
}

export default function App() {
  const [token, setToken] = useState(() => localStorage.getItem(TOKEN_KEY) || '')
  const [page, setPage] = useState('books')
  const [books, setBooks] = useState([])
  const [loans, setLoans] = useState([])
  const [reports, setReports] = useState([])
  const [query, setQuery] = useState('')
  const [authorQuery, setAuthorQuery] = useState('')
  const [bookPage, setBookPage] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [totalBooks, setTotalBooks] = useState(0)
  const [busy, setBusy] = useState(false)
  const [liveConnected, setLiveConnected] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [reminder, setReminder] = useState('')
  const [showAdd, setShowAdd] = useState(false)
  const [editingIsbn, setEditingIsbn] = useState('')
  const [editingVersion, setEditingVersion] = useState(null)
  const [coverRevision, setCoverRevision] = useState(0)
  const [selectedBook, setSelectedBook] = useState(null)
  const [bookForm, setBookForm] = useState({ isbn:'', title:'', authors:'', year:new Date().getFullYear(), copies:1 })
  const claims = useMemo(() => token ? decodePayload(token) : {}, [token])
  const roles = claims.roles || []
  const isStaff = roles.includes('ADMIN') || roles.includes('LIBRARIAN')
  const username = claims.sub || 'Пользователь'

  function login(value) { localStorage.setItem(TOKEN_KEY, value); setToken(value) }
  function logout() { localStorage.removeItem(TOKEN_KEY); setToken(''); setBooks([]); setLoans([]) }

  async function loadBooks(pageNumber = bookPage, filters = { title: query, author: authorQuery }) {
    setBusy(true); setError('')
    try {
      const params = new URLSearchParams({ page: String(pageNumber), size: '10' })
      if (filters.title.trim()) params.set('title', filters.title.trim())
      if (filters.author.trim()) params.set('author', filters.author.trim())
      const data = await api(`/api/books/search?${params}`, { token })
      setBooks(data.content || [])
      setBookPage(data.page || 0)
      setTotalPages(data.totalPages || 0)
      setTotalBooks(data.totalElements || 0)
    } catch (e) { setError(e.message) } finally { setBusy(false) }
  }
  async function loadLoans() {
    setBusy(true); setError('')
    try {
      const data = page === 'myLoans'
        ? await api('/api/me/loans', { token })
        : await api('/api/loans?page=0&size=50', { token })
      setLoans(Array.isArray(data) ? data : (data.content || []))
    } catch (e) { setError(e.message) } finally { setBusy(false) }
  }
  async function loadReports() {
    setBusy(true); setError('')
    try { setReports(await api('/api/reports/files', { token })) }
    catch (e) { setError(e.message) } finally { setBusy(false) }
  }
  async function generateReport() {
    setBusy(true); setError(''); setNotice('')
    try {
      const result = await api('/api/reports/files', { token, method: 'POST' })
      setNotice(`Отчёт сформирован: ${result.filename}`)
      setReports(await api('/api/reports/files', { token }))
    } catch (e) { setError(e.message) } finally { setBusy(false) }
  }
  async function downloadReport(filename) {
    try {
      const response = await fetch(`/api/reports/files/${encodeURIComponent(filename)}`, { headers: { Authorization: `Bearer ${token}` } })
      if (!response.ok) throw new Error(`Не удалось скачать отчёт (${response.status})`)
      const url = URL.createObjectURL(await response.blob())
      const link = document.createElement('a'); link.href = url; link.download = filename; link.click()
      URL.revokeObjectURL(url)
    } catch (e) { setError(e.message) }
  }
  useEffect(() => {
    if (!token) return
    if (page === 'books') loadBooks()
    if (page === 'loans' || page === 'myLoans') loadLoans()
    if (page === 'reports') loadReports()
  }, [token, page])
  useEffect(() => {
    if (!token) return
    let socket
    let retryTimer
    let stopped = false

    function connect() {
      if (stopped) return
      const scheme = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
      socket = new WebSocket(`${scheme}//${window.location.host}/ws`)
      socket.onopen = () => socket.send(`CONNECT\naccept-version:1.2\nhost:localhost\nAuthorization:Bearer ${token}\n\n\0`)
      socket.onmessage = event => {
        for (const rawFrame of String(event.data).split('\0')) {
          const frame = rawFrame.trimStart()
          if (frame.startsWith('CONNECTED')) {
            setLiveConnected(true)
            if (roles.includes('ADMIN') || roles.includes('LIBRARIAN')) {
              socket.send('SUBSCRIBE\nid:loan-updates\ndestination:/topic/loans\nack:auto\n\n\0')
            }
            if (roles.includes('READER')) {
              socket.send('SUBSCRIBE\nid:reader-notifications\ndestination:/user/queue/notifications\nack:auto\n\n\0')
            }
          } else if (frame.startsWith('MESSAGE')) {
            if (frame.includes('destination:/user/queue/notifications') || frame.includes('subscription:reader-notifications')) {
              const bodyStart = frame.indexOf('\n\n')
              try {
                const notification = JSON.parse(bodyStart >= 0 ? frame.slice(bodyStart + 2) : '{}')
                setReminder(notification.message || 'Скоро нужно вернуть книгу')
                window.setTimeout(() => setReminder(''), 10000)
              } catch { setReminder('Скоро нужно вернуть книгу') }
              continue
            }
            if (page === 'loans' || page === 'myLoans') loadLoans()
            if (page === 'loans' || page === 'books') loadBooks()
          }
        }
      }
      socket.onclose = () => {
        setLiveConnected(false)
        if (!stopped) retryTimer = window.setTimeout(connect, 2500)
      }
      socket.onerror = () => socket.close()
    }

    connect()
    return () => {
      stopped = true
      setLiveConnected(false)
      window.clearTimeout(retryTimer)
      if (socket?.readyState === WebSocket.OPEN) socket.send('DISCONNECT\n\n\0')
      socket?.close()
    }
  }, [token, page, query, authorQuery])
  useEffect(() => {
    if (!token || liveConnected) return
    const timer = window.setInterval(() => {
      if (page === 'books') loadBooks()
      if (page === 'loans' || page === 'myLoans') loadLoans()
      if (page === 'loans') loadBooks()
    }, 5000)
    return () => window.clearInterval(timer)
  }, [token, page, query, authorQuery, liveConnected])
  async function search(e) { e.preventDefault(); await loadBooks(0) }
  async function createBook(e) {
    e.preventDefault(); setError(''); setNotice('')
    try {
      if (editingIsbn) {
        await api(`/api/books/${encodeURIComponent(editingIsbn)}`, { token, method:'PUT', body:JSON.stringify({
          title:bookForm.title, year:Number(bookForm.year), copies:Number(bookForm.copies), version:editingVersion
        }) })
        setNotice('Изменения сохранены')
      } else {
        await api('/api/books', { token, method:'POST', body:JSON.stringify({
          isbn:bookForm.isbn, title:bookForm.title,
          authors:bookForm.authors.split(',').map(x=>x.trim()).filter(Boolean),
          year:Number(bookForm.year), copies:Number(bookForm.copies)
        }) })
        setNotice('Книга добавлена в каталог')
      }
      setShowAdd(false); setEditingIsbn(''); setEditingVersion(null)
      setBookForm({isbn:'',title:'',authors:'',year:new Date().getFullYear(),copies:1})
      await loadBooks()
      if (selectedBook) {
        const updated = await api(`/api/books/${encodeURIComponent(selectedBook.isbn)}`, { token })
        setSelectedBook(updated)
      }
    } catch (e) {
      setError(e.message.includes('409') || e.message.toLowerCase().includes('version')
        ? 'Книгу уже изменили. Закройте окно, откройте её заново и повторите редактирование.'
        : e.message)
    }
  }
  async function editBook(book) {
    try {
      const current = await api(`/api/books/${encodeURIComponent(book.isbn)}`, { token })
      setBookForm({ isbn:current.isbn, title:current.title, authors:(current.authors || []).join(', '), year:current.year, copies:current.totalCopies })
      setEditingIsbn(current.isbn); setEditingVersion(current.version); setSelectedBook(null); setShowAdd(true)
    } catch (e) { setError(e.message) }
  }
  function startNewBook() {
    setBookForm({isbn:'',title:'',authors:'',year:new Date().getFullYear(),copies:1})
    setEditingIsbn(''); setEditingVersion(null); setSelectedBook(null); setShowAdd(true)
  }
  async function issueBook(e) {
    e.preventDefault(); const form = new FormData(e.currentTarget)
    try {
      await api('/api/loans', { token, method:'POST', body:JSON.stringify({ cardNumber:form.get('cardNumber'), isbn:form.get('isbn') }) })
      setNotice('Книга выдана'); e.currentTarget.reset(); await Promise.all([loadLoans(), loadBooks()])
    } catch (e) { setError(e.message) }
  }
  async function returnBook(id) {
    try { await api(`/api/loans/${id}/return`, { token, method:'POST' }); setNotice('Возврат оформлен'); await Promise.all([loadLoans(), loadBooks()]) }
    catch (e) { setError(e.message) }
  }
  async function deleteBook(isbn) {
    if (!confirm('Удалить книгу из каталога?')) return
    try { await api(`/api/books/${encodeURIComponent(isbn)}`, { token, method:'DELETE' }); setNotice('Книга удалена'); await loadBooks() }
    catch (e) { setError(e.message) }
  }
  async function viewBook(book) {
    try { setSelectedBook(await api(`/api/books/${encodeURIComponent(book.isbn)}`, { token })) }
    catch (e) { setError(e.message) }
  }
  async function uploadCover(event, isbn) {
    const file = event.target.files?.[0]
    if (!file) return
    const form = new FormData(); form.append('file', file)
    try {
      const response = await fetch(`/api/books/${encodeURIComponent(isbn)}/cover`, {
        method: 'PUT', body: form, headers: { Authorization: `Bearer ${token}` }
      })
      if (!response.ok) throw new Error(`Не удалось загрузить обложку (${response.status})`)
      setNotice('Обложка загружена'); setCoverRevision(value => value + 1)
    } catch (e) { setError(e.message) } finally { event.target.value = '' }
  }
  async function deleteCover(isbn) {
    try {
      const response = await fetch(`/api/books/${encodeURIComponent(isbn)}/cover`, {
        method: 'DELETE', headers: { Authorization: `Bearer ${token}` }
      })
      if (!response.ok) throw new Error(`Не удалось удалить обложку (${response.status})`)
      setNotice('Загруженная обложка удалена'); setCoverRevision(value => value + 1)
    } catch (e) { setError(e.message) }
  }

  if (!token) return <Login onLogin={login} />
  return <div className="app-layout">
    <aside className="sidebar">
      <div className="brand"><div className="brand-mark small">L</div><div><b>Library</b><span>Управление библиотекой</span></div></div>
      <div className="nav-caption">РАБОЧАЯ ОБЛАСТЬ</div>
      <button className={page==='books'?'nav-item active':'nav-item'} onClick={()=>setPage('books')}>▦ <span>Каталог книг</span></button>
      {isStaff && <button className={page==='loans'?'nav-item active':'nav-item'} onClick={()=>setPage('loans')}>⇄ <span>Выдачи</span></button>}
      {isStaff && <button className={page==='reports'?'nav-item active':'nav-item'} onClick={()=>setPage('reports')}>+ <span>Отчёты</span></button>}
      {!isStaff && <button className={page==='myLoans'?'nav-item active':'nav-item'} onClick={()=>setPage('myLoans')}>▤ <span>Мои книги</span></button>}
      <div className="sidebar-bottom"><div className="user-chip"><div className="avatar">{username.slice(0,1).toUpperCase()}</div><div><b>{username}</b><span>{roles.join(', ') || 'Пользователь'}</span></div></div><button className="logout" onClick={logout}>Выйти ↗</button></div>
    </aside>
    <main className="content">
      <header className="topbar"><div><span className="eyebrow">ПАНЕЛЬ УПРАВЛЕНИЯ</span><h1>{page==='books'?'Каталог книг':page==='loans'?'Выдачи книг':page==='reports'?'Отчёты': 'Мои книги'}</h1></div><div className="top-user">{username}<span className="online-dot"/></div></header>
      {reminder && <div className="reader-toast" role="status">{reminder}<button onClick={()=>setReminder('')} aria-label="Закрыть">×</button></div>}
      {error && <div className="alert error">{error}<button onClick={()=>setError('')}>×</button></div>}
      {notice && <div className="alert success">{notice}<button onClick={()=>setNotice('')}>×</button></div>}
      {page==='books' && <section className="panel">
        <div className="panel-head"><div><h2>Библиотечный каталог</h2><p className="muted">Поиск, просмотр и управление книжным фондом</p></div>{isStaff && <button className="primary" onClick={()=>showAdd ? setShowAdd(false) : startNewBook()}>{showAdd?'Закрыть форму':'＋ Добавить книгу'}</button>}</div>
        <form className="search-row" onSubmit={search}><input placeholder="Поиск по названию книги…" value={query} onChange={e=>setQuery(e.target.value)} /><input placeholder="Автор" value={authorQuery} onChange={e=>setAuthorQuery(e.target.value)} /><button className="secondary">Найти</button><button type="button" className="ghost" onClick={()=>{setQuery('');setAuthorQuery('');setBookPage(0);loadBooks(0,{title:'',author:''})}}>Сбросить</button></form>
        {showAdd && <form className="book-form" onSubmit={createBook}><h3>{editingIsbn?'Редактирование книги':'Новая книга'}</h3><div className="form-grid">
          {!editingIsbn && <label>ISBN<input required value={bookForm.isbn} onChange={e=>setBookForm({...bookForm,isbn:e.target.value})}/></label>}
          <label>Название<input required value={bookForm.title} onChange={e=>setBookForm({...bookForm,title:e.target.value})}/></label>
          {!editingIsbn && <label>Авторы (через запятую)<input required value={bookForm.authors} onChange={e=>setBookForm({...bookForm,authors:e.target.value})}/></label>}
          <label>Год<input type="number" required value={bookForm.year} onChange={e=>setBookForm({...bookForm,year:e.target.value})}/></label>
          <label>Экземпляры<input type="number" min="1" required value={bookForm.copies} onChange={e=>setBookForm({...bookForm,copies:e.target.value})}/></label>
        </div><div className="actions"><button className="primary">{editingIsbn?'Сохранить изменения':'Сохранить книгу'}</button><button type="button" className="ghost" onClick={()=>{setShowAdd(false);setEditingIsbn('');setEditingVersion(null)}}>Отмена</button></div></form>}
        <div className="table-wrap"><table><thead><tr><th>Книга</th><th>ISBN</th><th>Год</th><th>Всего</th><th>Свободно</th>{isStaff&&<th>Действия</th>}</tr></thead><tbody>
          {books.map(b=><tr key={b.isbn}><td><div className="book-cell"><Cover isbn={b.isbn} title={b.title}/><div><button className="book-title" onClick={()=>viewBook(b)}>{b.title}</button><small>{(b.authors||[]).join(', ')}</small></div></div></td><td className="mono">{b.isbn}</td><td>{b.year}</td><td>{b.totalCopies}</td><td><span className={b.availableCopies>0?'stock good':'stock empty'}>{b.availableCopies}</span></td>{isStaff&&<td><button className="text-danger" onClick={()=>deleteBook(b.isbn)}>Удалить</button></td>}</tr>)}
          {!books.length && <tr><td colSpan={isStaff?6:5} className="empty">{busy?'Загрузка…':'Книги не найдены'}</td></tr>}
        </tbody></table></div>
        <div className="table-foot"><span>Найдено книг: <b>{totalBooks}</b></span><div className="pager"><button className="ghost" disabled={bookPage<=0} onClick={()=>loadBooks(bookPage-1)}>← Назад</button><span>Страница {totalPages ? bookPage+1 : 0} из {totalPages}</span><button className="ghost" disabled={bookPage+1>=totalPages} onClick={()=>loadBooks(bookPage+1)}>Дальше →</button><button className="ghost" onClick={()=>loadBooks(bookPage)}>↻ Обновить</button></div></div>
      </section>}
      {page==='reports' && <section className="panel">
        <div className="panel-head"><div><h2>Отчёт о просроченных выдачах</h2><p className="muted">CSV со списком книг, которые не вернули в срок</p></div><button className="primary" onClick={generateReport} disabled={busy}>Сформировать отчёт сейчас</button></div>
        <div className="table-wrap"><table><thead><tr><th>Отчёт</th><th>Действие</th></tr></thead><tbody>
          {reports.map(filename=><tr key={filename}><td>{filename}</td><td><button className="text-action" onClick={()=>downloadReport(filename)}>Скачать CSV</button></td></tr>)}
          {!reports.length && <tr><td colSpan="2" className="empty">{busy?'Загрузка…':'Отчётов пока нет'}</td></tr>}
        </tbody></table></div>
      </section>}
      {page==='loans' && <section className="panel">
        <div className="panel-head"><div><h2>Выдачи книг</h2><p className="muted">Выдача и возврат книг читателям</p></div><button className="secondary" onClick={loadLoans}>↻ Обновить</button></div>
        <form className="issue-form" onSubmit={issueBook}><label>Номер билета<input name="cardNumber" placeholder="Например, 10001" required /></label><label>ISBN книги<input name="isbn" placeholder="ISBN" required /></label><button className="primary">Выдать книгу</button></form>
        <div className="table-wrap"><table><thead><tr><th>ID</th><th>ISBN</th><th>Билет читателя</th><th>Выдана</th><th>Вернуть до</th><th>Статус</th><th></th></tr></thead><tbody>
          {loans.map(l=>{const status=l.returnedOn?'returned':l.overdue?'overdue':'active';return <tr key={l.id}><td>{l.id}</td><td className="mono">{l.isbn}</td><td>{l.cardNumber}</td><td>{l.issuedOn}</td><td>{l.dueOn}</td><td><span className={`status ${status}`}>{l.returnedOn?'Возвращена':l.overdue?'Просрочена':'Активна'}</span></td><td>{!l.returnedOn&&<button className="text-action" onClick={()=>returnBook(l.id)}>Возврат</button>}</td></tr>})}
          {!loans.length && <tr><td colSpan="7" className="empty">{busy?'Загрузка…':'Выдач пока нет'}</td></tr>}
        </tbody></table></div>
      </section>}
      {page==='myLoans' && <section className="panel"><div className="panel-head"><div><h2>Мои книги</h2><p className="muted">Ваши текущие и прошлые выдачи</p></div><button className="secondary" onClick={loadLoans}>↻ Обновить</button></div>
        <div className="table-wrap"><table><thead><tr><th>ISBN</th><th>Выдана</th><th>Вернуть до</th><th>Возвращена</th><th>Статус</th></tr></thead><tbody>
          {loans.map(l=><tr key={l.id}><td className="mono">{l.isbn}</td><td>{l.issuedOn}</td><td>{l.dueOn}</td><td>{l.returnedOn||'—'}</td><td><span className={l.overdue?'status overdue':'status active'}>{l.returnedOn?'Возвращена':l.overdue?'Просрочена':'Активна'}</span></td></tr>)}
          {!loans.length && <tr><td colSpan="5" className="empty">Выдач пока нет</td></tr>}
        </tbody></table></div>
      </section>}
      {selectedBook && <div className="modal-backdrop" onClick={()=>setSelectedBook(null)}>
        <section className="book-modal" role="dialog" aria-modal="true" aria-labelledby="book-detail-title" onClick={e=>e.stopPropagation()}>
          <button className="modal-close" onClick={()=>setSelectedBook(null)} aria-label="Закрыть">×</button>
          <div className="book-detail-layout">
            <Cover key={`${selectedBook.isbn}-${coverRevision}`} isbn={selectedBook.isbn} title={selectedBook.title} large />
            <div className="book-detail-info">
              <span className="eyebrow">ИНФОРМАЦИЯ О КНИГЕ</span>
              <h2 id="book-detail-title">{selectedBook.title}</h2>
              <p className="detail-authors">{(selectedBook.authors||[]).join(', ') || 'Автор не указан'}</p>
              <dl className="detail-list">
                <div><dt>ISBN</dt><dd>{selectedBook.isbn}</dd></div>
                <div><dt>Год издания</dt><dd>{selectedBook.year}</dd></div>
                <div><dt>Всего экземпляров</dt><dd>{selectedBook.totalCopies}</dd></div>
                <div><dt>Свободно</dt><dd>{selectedBook.availableCopies}</dd></div>
              </dl>
              <div className="detail-actions">
                <span className={selectedBook.availableCopies>0?'stock good':'stock empty'}>{selectedBook.availableCopies>0?'Есть в наличии':'Нет свободных экземпляров'}</span>
                {isStaff && <button className="secondary" onClick={()=>editBook(selectedBook)}>Редактировать</button>}
                <button className="secondary" onClick={()=>setSelectedBook(null)}>Закрыть</button>
              </div>
              {isStaff && <div className="cover-actions"><label className="secondary file-button">Загрузить обложку<input type="file" accept="image/*" onChange={event=>uploadCover(event,selectedBook.isbn)}/></label><button className="ghost" onClick={()=>deleteCover(selectedBook.isbn)}>Удалить загруженную</button></div>}
            </div>
          </div>
        </section>
      </div>}
      <footer className="footer-note">Library Management System <span>React · Spring Boot REST API</span></footer>
    </main>
  </div>
}
