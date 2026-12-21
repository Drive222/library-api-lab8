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
        // A missing remote record should only hide its image, not break the catalog.
      }
    }

    setSource(3)
  }

  function handleImageLoad(event) {
    // Open Library returns a 1x1 transparent image when an ISBN cover is missing.
    // The browser considers it loaded, so onError never runs and /details is skipped.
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
  const [query, setQuery] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [showAdd, setShowAdd] = useState(false)
  const [selectedBook, setSelectedBook] = useState(null)
  const [bookForm, setBookForm] = useState({ isbn:'', title:'', authors:'', year:new Date().getFullYear(), copies:1 })
  const claims = useMemo(() => token ? decodePayload(token) : {}, [token])
  const roles = claims.roles || []
  const isStaff = roles.includes('ADMIN') || roles.includes('LIBRARIAN')
  const username = claims.sub || 'Пользователь'

  function login(value) { localStorage.setItem(TOKEN_KEY, value); setToken(value) }
  function logout() { localStorage.removeItem(TOKEN_KEY); setToken(''); setBooks([]); setLoans([]) }

  async function loadBooks() {
    setBusy(true); setError('')
    try {
      const data = await api(`/api/books/search?title=${encodeURIComponent(query)}&page=0&size=50`, { token })
      setBooks(data.content || [])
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
  useEffect(() => {
    if (!token) return
    if (page === 'books') loadBooks()
    if (page === 'loans' || page === 'myLoans') loadLoans()
  }, [token, page])
  async function search(e) { e.preventDefault(); await loadBooks() }
  async function createBook(e) {
    e.preventDefault(); setError(''); setNotice('')
    try {
      await api('/api/books', { token, method:'POST', body:JSON.stringify({
        isbn:bookForm.isbn, title:bookForm.title,
        authors:bookForm.authors.split(',').map(x=>x.trim()).filter(Boolean),
        year:Number(bookForm.year), copies:Number(bookForm.copies)
      }) })
      setNotice('Книга добавлена в каталог'); setShowAdd(false)
      setBookForm({isbn:'',title:'',authors:'',year:new Date().getFullYear(),copies:1})
      await loadBooks()
    } catch (e) { setError(e.message) }
  }
  async function issueBook(e) {
    e.preventDefault(); const form = new FormData(e.currentTarget)
    try {
      await api('/api/loans', { token, method:'POST', body:JSON.stringify({ cardNumber:form.get('cardNumber'), isbn:form.get('isbn') }) })
      setNotice('Книга выдана'); e.currentTarget.reset(); await loadLoans()
    } catch (e) { setError(e.message) }
  }
  async function returnBook(id) {
    try { await api(`/api/loans/${id}/return`, { token, method:'POST' }); setNotice('Возврат оформлен'); await loadLoans() }
    catch (e) { setError(e.message) }
  }
  async function deleteBook(isbn) {
    if (!confirm('Удалить книгу из каталога?')) return
    try { await api(`/api/books/${encodeURIComponent(isbn)}`, { token, method:'DELETE' }); setNotice('Книга удалена'); await loadBooks() }
    catch (e) { setError(e.message) }
  }

  if (!token) return <Login onLogin={login} />
  return <div className="app-layout">
    <aside className="sidebar">
      <div className="brand"><div className="brand-mark small">L</div><div><b>Library</b><span>Управление библиотекой</span></div></div>
      <div className="nav-caption">РАБОЧАЯ ОБЛАСТЬ</div>
      <button className={page==='books'?'nav-item active':'nav-item'} onClick={()=>setPage('books')}>▦ <span>Каталог книг</span></button>
      {isStaff && <button className={page==='loans'?'nav-item active':'nav-item'} onClick={()=>setPage('loans')}>⇄ <span>Выдачи</span></button>}
      {!isStaff && <button className={page==='myLoans'?'nav-item active':'nav-item'} onClick={()=>setPage('myLoans')}>▤ <span>Мои книги</span></button>}
      <div className="sidebar-bottom"><div className="user-chip"><div className="avatar">{username.slice(0,1).toUpperCase()}</div><div><b>{username}</b><span>{roles.join(', ') || 'Пользователь'}</span></div></div><button className="logout" onClick={logout}>Выйти ↗</button></div>
    </aside>
    <main className="content">
      <header className="topbar"><div><span className="eyebrow">ПАНЕЛЬ УПРАВЛЕНИЯ</span><h1>{page==='books'?'Каталог книг':page==='loans'?'Выдачи книг':'Мои книги'}</h1></div><div className="top-user">{username}<span className="online-dot"/></div></header>
      {error && <div className="alert error">{error}<button onClick={()=>setError('')}>×</button></div>}
      {notice && <div className="alert success">{notice}<button onClick={()=>setNotice('')}>×</button></div>}
      {page==='books' && <section className="panel">
        <div className="panel-head"><div><h2>Библиотечный каталог</h2><p className="muted">Поиск, просмотр и управление книжным фондом</p></div>{isStaff && <button className="primary" onClick={()=>setShowAdd(!showAdd)}>＋ Добавить книгу</button>}</div>
        <form className="search-row" onSubmit={search}><input placeholder="Поиск по названию книги…" value={query} onChange={e=>setQuery(e.target.value)} /><button className="secondary">Найти</button><button type="button" className="ghost" onClick={()=>{setQuery('');setTimeout(loadBooks,0)}}>Сбросить</button></form>
        {showAdd && <form className="book-form" onSubmit={createBook}><h3>Новая книга</h3><div className="form-grid">
          <label>ISBN<input required value={bookForm.isbn} onChange={e=>setBookForm({...bookForm,isbn:e.target.value})}/></label>
          <label>Название<input required value={bookForm.title} onChange={e=>setBookForm({...bookForm,title:e.target.value})}/></label>
          <label>Авторы (через запятую)<input required value={bookForm.authors} onChange={e=>setBookForm({...bookForm,authors:e.target.value})}/></label>
          <label>Год<input type="number" required value={bookForm.year} onChange={e=>setBookForm({...bookForm,year:e.target.value})}/></label>
          <label>Экземпляры<input type="number" min="1" required value={bookForm.copies} onChange={e=>setBookForm({...bookForm,copies:e.target.value})}/></label>
        </div><div className="actions"><button className="primary">Сохранить книгу</button><button type="button" className="ghost" onClick={()=>setShowAdd(false)}>Отмена</button></div></form>}
        <div className="table-wrap"><table><thead><tr><th>Книга</th><th>ISBN</th><th>Год</th><th>Всего</th><th>Свободно</th>{isStaff&&<th>Действия</th>}</tr></thead><tbody>
          {books.map(b=><tr key={b.isbn}><td><div className="book-cell"><Cover isbn={b.isbn} title={b.title}/><div><button className="book-title" onClick={()=>setSelectedBook(b)}>{b.title}</button><small>{(b.authors||[]).join(', ')}</small></div></div></td><td className="mono">{b.isbn}</td><td>{b.year}</td><td>{b.totalCopies}</td><td><span className={b.availableCopies>0?'stock good':'stock empty'}>{b.availableCopies}</span></td>{isStaff&&<td><button className="text-danger" onClick={()=>deleteBook(b.isbn)}>Удалить</button></td>}</tr>)}
          {!books.length && <tr><td colSpan={isStaff?6:5} className="empty">{busy?'Загрузка…':'Книги не найдены'}</td></tr>}
        </tbody></table></div>
        <div className="table-foot">Найдено книг: <b>{books.length}</b><button className="ghost" onClick={loadBooks}>↻ Обновить</button></div>
      </section>}
      {page==='loans' && <section className="panel">
        <div className="panel-head"><div><h2>Активные выдачи</h2><p className="muted">Выдача и возврат книг читателям</p></div><button className="secondary" onClick={loadLoans}>↻ Обновить</button></div>
        <form className="issue-form" onSubmit={issueBook}><label>Номер билета<input name="cardNumber" placeholder="Например, 10001" required /></label><label>ISBN книги<input name="isbn" placeholder="ISBN" required /></label><button className="primary">Выдать книгу</button></form>
        <div className="table-wrap"><table><thead><tr><th>ID</th><th>ISBN</th><th>Билет читателя</th><th>Выдана</th><th>Вернуть до</th><th>Статус</th><th></th></tr></thead><tbody>
          {loans.map(l=><tr key={l.id}><td>{l.id}</td><td className="mono">{l.isbn}</td><td>{l.cardNumber}</td><td>{l.issuedOn}</td><td>{l.dueOn}</td><td><span className={l.overdue?'status overdue':'status active'}>{l.overdue?'Просрочена':'Активна'}</span></td><td>{!l.returnedOn&&<button className="text-action" onClick={()=>returnBook(l.id)}>Возврат</button>}</td></tr>)}
          {!loans.length && <tr><td colSpan="7" className="empty">{busy?'Загрузка…':'Активных выдач нет'}</td></tr>}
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
            <Cover key={selectedBook.isbn} isbn={selectedBook.isbn} title={selectedBook.title} large />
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
                <button className="secondary" onClick={()=>setSelectedBook(null)}>Закрыть</button>
              </div>
            </div>
          </div>
        </section>
      </div>}
      <footer className="footer-note">Library Management System <span>React · Spring Boot REST API</span></footer>
    </main>
  </div>
}
