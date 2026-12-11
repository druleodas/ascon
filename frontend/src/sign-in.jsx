import { useState } from 'react';
import { Eye, EyeOff, FlaskConical, LoaderCircle, LockKeyhole, UserRound } from 'lucide-react';

export function SignIn({ onSignIn, checking, sessionError }) {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [revealed, setRevealed] = useState(false);
  const [pending, setPending] = useState(false);
  const [error, setError] = useState('');

  async function submit(event) {
    event.preventDefault();
    setPending(true);
    setError('');
    try {
      await onSignIn({ username, password });
    } catch (failure) {
      setError(failure.message);
    } finally {
      setPending(false);
    }
  }

  return <main className="sign-in-shell">
    <div className="sign-in-layout">
      <div className="sign-in-brand">
        <span className="brand-symbol"><FlaskConical size={27} strokeWidth={1.75} /></span>
        <span><strong>ASCON</strong><small>QA STUDIO</small></span>
      </div>
      <section className="sign-in-panel" aria-labelledby="sign-in-title">
        <div className="sign-in-heading">
          <span className="sign-in-lock"><LockKeyhole size={21} /></span>
          <h1 id="sign-in-title">Sign in</h1>
          <p>Access your test plans, suites, and reports.</p>
        </div>
        <form onSubmit={submit}>
          <div className="sign-in-field"><label htmlFor="studio-username">Username</label>
            <span><UserRound size={17} /><input id="studio-username" name="username" autoComplete="off" required
              value={username} onChange={event => setUsername(event.target.value)} /></span>
          </div>
          <div className="sign-in-field"><label htmlFor="studio-password">Password</label>
            <span><LockKeyhole size={17} /><input id="studio-password" name="password" autoComplete="current-password" required
              type={revealed ? 'text' : 'password'} value={password}
              onChange={event => setPassword(event.target.value)} />
              <button className="icon-button" type="button" aria-label={revealed ? 'Hide password' : 'Show password'}
                onClick={() => setRevealed(current => !current)}>
                {revealed ? <EyeOff size={17} /> : <Eye size={17} />}
              </button>
            </span>
          </div>
          {(error || sessionError) && <p className="sign-in-error" role="alert">{error || sessionError}</p>}
          <button type="submit" className="button primary sign-in-submit" disabled={checking || pending}>
            {(checking || pending) && <LoaderCircle size={17} className="spin" />}
            {checking ? 'Checking session' : pending ? 'Signing in' : 'Sign in'}
          </button>
        </form>
      </section>
    </div>
  </main>;
}
