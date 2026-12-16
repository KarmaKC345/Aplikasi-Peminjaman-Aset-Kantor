import { render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router'
import { beforeEach, describe, expect, it } from 'vitest'
import { saveSession } from '../lib/session'
import { AuthProvider } from './AuthContext'
import RequireRole from './RequireRole'

function renderAt(path) {
  return render(
    <MemoryRouter initialEntries={[path]}>
      <AuthProvider>
        <Routes>
          <Route path="/login" element={<p>halaman login</p>} />
          <Route path="/admin" element={<RequireRole role="ADMIN"><p>halaman admin</p></RequireRole>} />
          <Route path="/user" element={<RequireRole role="USER"><p>halaman user</p></RequireRole>} />
        </Routes>
      </AuthProvider>
    </MemoryRouter>,
  )
}

const signInAs = (role) =>
  saveSession({
    token: 't',
    expiresAt: new Date(Date.now() + 3_600_000).toISOString(),
    user: { id: 1, username: 'x', fullName: 'X', role },
  })

describe('RequireRole', () => {
  beforeEach(() => localStorage.clear())

  it('sends visitors without a session to the login page', () => {
    renderAt('/admin')
    expect(screen.getByText('halaman login')).toBeInTheDocument()
  })

  it('keeps a USER out of the admin page', () => {
    signInAs('USER')
    renderAt('/admin')
    expect(screen.getByText('halaman user')).toBeInTheDocument()
    expect(screen.queryByText('halaman admin')).not.toBeInTheDocument()
  })

  it('keeps an ADMIN out of the user page', () => {
    signInAs('ADMIN')
    renderAt('/user')
    expect(screen.getByText('halaman admin')).toBeInTheDocument()
  })

  it('treats an expired session as logged out', () => {
    saveSession({ token: 't', expiresAt: new Date(Date.now() - 1000).toISOString(), user: { role: 'ADMIN' } })
    renderAt('/admin')
    expect(screen.getByText('halaman login')).toBeInTheDocument()
  })
})
