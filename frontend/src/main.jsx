import { useState, useEffect } from 'react';
import { createRoot } from 'react-dom/client';
import './style.css';

async function api(auth, path, method = 'GET', body) {
  const headers = { 'Content-Type': 'application/json' };
  if (auth) headers.Authorization = auth;
  const res = await fetch('/api' + path, { method, headers, body: body && JSON.stringify(body) });
  if (!res.ok) throw new Error({ 400: 'Please fill in every field correctly.', 401: 'Wrong username or password.', 409: 'Username already taken.', 429: 'Too many wrong attempts. Wait 5 minutes.' }[res.status] || 'Server error. Is the backend running?');
  return res.text();
}

function Login({ onLogin }) {
  const [username, setU] = useState(''), [password, setP] = useState(''), [error, setError] = useState('');
  async function go(signup) {
    try {
      if (signup) await api('', '/register', 'POST', { username, password });
      const auth = 'Bearer ' + await api('', '/login', 'POST', { username, password });
      onLogin({ auth, username, role: await api(auth, '/me') });
    } catch (e) { setError(e.message); }
  }
  return (
    <div className="auth">
      <aside>
        <h1>AI Help Desk</h1>
        <p>Report a problem. AI sorts it and helps our team reply.</p>
        <ul><li>Automatic category and priority</li><li>AI-drafted replies for agents</li><li>Track every ticket in one place</li></ul>
      </aside>
      <form onSubmit={e => { e.preventDefault(); go(false); }}>
        <h2>Welcome</h2>
        <label>Username<input value={username} onChange={e => setU(e.target.value)} autoFocus /></label>
        <label>Password<input type="password" placeholder="6+ characters" value={password} onChange={e => setP(e.target.value)} /></label>
        <button>Log in</button>
        <button type="button" className="light" onClick={() => go(true)}>Create account</button>
        <p role="alert">{error}</p>
      </form>
    </div>
  );
}

function TicketCard({ t, agent, onResolve, auth }) {
  const [reply, setReply] = useState(t.draft || '');
  useEffect(() => { if (t.draft) setReply(old => old || t.draft); }, [t.draft]);
  const [chat, setChat] = useState(null), [text, setText] = useState('');
  const path = `/tickets/${t.id}/comments`;
  const open = async () => setChat(JSON.parse(await api(auth, path)));
  const send = async () => {
    try { await api(auth, path, 'POST', { text }); setText(''); await open(); } catch (e) { alert(e.message); }
  };
  return (
    <article className="card">
      <span className={'tag ' + t.priority}>{t.priority}</span> <span className="tag">{t.category}</span> <span className="tag">{t.status}</span>
      <h3>{t.title}</h3>
      <p>{t.description}</p>
      {agent && <small>From {t.owner}</small>}
      {t.reply && <p className="reply">{t.reply}</p>}
      {agent && t.status === 'OPEN' && <>
        <textarea rows="4" value={reply} onChange={e => setReply(e.target.value)} placeholder="Write a reply (AI draft appears here when available)" />
        <button onClick={() => onResolve(t.id, reply)}>Send and resolve</button>
      </>}
      <div><button className="light" onClick={() => chat ? setChat(null) : open()}>{chat ? 'Hide comments' : 'Comments'}</button></div>
      {chat && <>
        {chat.map(c => <p key={c.id}><b>{c.author}:</b> {c.text}</p>)}
        <input placeholder="Write a comment" maxLength="500" value={text} onChange={e => setText(e.target.value)} />
        <button onClick={send}>Send</button>
      </>}
    </article>
  );
}

function Dashboard({ user, logout }) {
  const agent = user.role === 'AGENT', admin = user.role === 'ADMIN';
  const [page, setPage] = useState('Dashboard'), [dark, setDark] = useState(false);
  const [name, setName] = useState(''), [pass, setPass] = useState('');
  useEffect(() => { document.documentElement.dataset.theme = dark ? 'dark' : ''; }, [dark]);
  const pages = ['Dashboard', 'Tickets', ...(admin ? ['Agents'] : agent ? [] : ['New ticket'])];
  const chart = (title, key, values) => <div className="card"><h2>{title}</h2>
    {values.map(v => <div className="bar" key={v}><span>{v}</span>
      <meter min="0" max={tickets.length || 1} value={tickets.filter(t => t[key] === v).length} />
      <b>{tickets.filter(t => t[key] === v).length}</b></div>)}</div>;
  const [tickets, setTickets] = useState([]), [search, setSearch] = useState(''), [filter, setFilter] = useState('ALL');
  const [title, setTitle] = useState(''), [description, setDescription] = useState('');
  const [busy, setBusy] = useState(false), [error, setError] = useState('');
  const load = async () => setTickets(JSON.parse(await api(user.auth, '/tickets')));
  useEffect(() => {
    load().catch(e => setError(e.message));
    const timer = setInterval(() => load().catch(() => {}), 5000); // picks up AI drafts
    return () => clearInterval(timer);
  }, []);
  async function run(action) {
    setBusy(true); setError('');
    try { await action(); await load(); } catch (e) { setError(e.message); }
    setBusy(false);
  }
  const create = () => run(async () => {
    await api(user.auth, '/tickets', 'POST', { title, description });
    setTitle(''); setDescription(''); setPage('Tickets');
  });
  const resolve = (id, reply) => run(() => api(user.auth, '/tickets/' + id, 'PUT', { reply }));
  const shown = tickets.filter(t => (filter === 'ALL' || t.status === filter) && (t.title + t.description).toLowerCase().includes(search.toLowerCase()));
  const count = f => tickets.filter(f).length;
  return (
    <main>
      <header><div><h1>AI Help Desk</h1>
        <nav>{pages.map(p => <button key={p} className={p === page ? 'active' : ''} onClick={() => setPage(p)}>{p}</button>)}</nav></div>
        <div>{user.username}<button onClick={() => setDark(!dark)}>{dark ? 'Light mode' : 'Dark mode'}</button><button onClick={logout}>Log out</button></div></header>
      <h2>{page}</h2>
      {page === 'Dashboard' && <>
      <section className="stats">
        {[['Total', tickets.length], ['Open', count(t => t.status === 'OPEN')], ['Resolved', count(t => t.status === 'RESOLVED')], ['High priority', count(t => t.priority === 'HIGH')]]
          .map(([label, n]) => <div className="card" key={label}><b>{n}</b>{label}</div>)}
      </section>
      {chart('By category', 'category', ['HARDWARE', 'SOFTWARE', 'NETWORK', 'ACCOUNT', 'OTHER'])}
      {chart('By priority', 'priority', ['HIGH', 'MEDIUM', 'LOW'])}
      </>}
      {page === 'Agents' && <div className="card">
        <input placeholder="Agent username" value={name} onChange={e => setName(e.target.value)} />
        <input placeholder="Password (6+)" type="password" value={pass} onChange={e => setPass(e.target.value)} />
        <button onClick={() => run(async () => { await api(user.auth, '/agents', 'POST', { username: name, password: pass }); setName(''); setPass(''); })}>Add agent</button>
      </div>}
      {page === 'New ticket' && <div className="card">
        <h2>Report a problem</h2>
        <input placeholder="Title" maxLength="100" value={title} onChange={e => setTitle(e.target.value)} />
        <textarea placeholder="Describe the problem" maxLength="1000" rows="3" value={description} onChange={e => setDescription(e.target.value)} />
        <button disabled={busy} onClick={create}>{busy ? 'AI is reading your ticket…' : 'Submit'}</button>
      </div>}
      <p role="alert">{error}</p>
      {page === 'Tickets' && <>
      <input placeholder="Search tickets" value={search} onChange={e => setSearch(e.target.value)} />
      <select value={filter} onChange={e => setFilter(e.target.value)}><option>ALL</option><option>OPEN</option><option>RESOLVED</option></select>
      <button className="light" onClick={() => run(async () => {})}>Refresh</button>
      {shown.map(t => <TicketCard key={t.id} t={t} agent={agent} onResolve={resolve} auth={user.auth} />)}
      </>}
    </main>
  );
}

function App() {
  const [user, setUser] = useState(null);
  return user ? <Dashboard user={user} logout={() => setUser(null)} /> : <Login onLogin={setUser} />;
}
createRoot(document.getElementById('root')).render(<App />);
