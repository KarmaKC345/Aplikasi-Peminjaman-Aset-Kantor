import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useState } from 'react'
import { describe, expect, it, vi } from 'vitest'
import Select from './Select'

const OPTIONS = [
  { value: 'Audio', label: 'Audio' },
  { value: 'Kamera', label: 'Kamera' },
  { value: 'Keyboard', label: 'Keyboard' },
  { value: 'Laptop', label: 'Laptop' },
]

function Harness({ initial = '' }) {
  const [value, setValue] = useState(initial)
  return (
    <>
      <label htmlFor="sel">Kategori</label>
      <Select id="sel" options={OPTIONS} value={value} onChange={setValue} placeholder="Pilih kategori" />
      <output data-testid="value">{value}</output>
    </>
  )
}

const trigger = () => screen.getByRole('combobox', { name: 'Kategori' })
const activeOption = () => document.getElementById(trigger().getAttribute('aria-activedescendant'))

describe('Select', () => {
  it('shows the placeholder until something is chosen', () => {
    render(<Harness />)
    expect(trigger()).toHaveTextContent('Pilih kategori')
    expect(trigger()).toHaveAttribute('aria-expanded', 'false')
  })

  it('opens with the keyboard, moves with the arrows, and picks with Enter', async () => {
    render(<Harness />)
    trigger().focus()

    await userEvent.keyboard('{ArrowDown}')
    expect(screen.getByRole('listbox')).toBeInTheDocument()
    expect(activeOption()).toHaveTextContent('Audio')

    await userEvent.keyboard('{ArrowDown}{ArrowDown}{Enter}')
    expect(screen.getByTestId('value')).toHaveTextContent('Keyboard')
    expect(screen.queryByRole('listbox')).not.toBeInTheDocument()
    expect(trigger()).toHaveFocus()
  })

  it('jumps to options by their first letter, cycling through matches', async () => {
    render(<Harness />)
    trigger().focus()

    await userEvent.keyboard('k')
    expect(activeOption()).toHaveTextContent('Kamera')
    await userEvent.keyboard('k')
    expect(activeOption()).toHaveTextContent('Keyboard')
  })

  it('opens on the currently selected option and marks it', async () => {
    render(<Harness initial="Laptop" />)
    await userEvent.click(trigger())

    expect(activeOption()).toHaveTextContent('Laptop')
    expect(screen.getByRole('option', { name: /Laptop/ })).toHaveAttribute('aria-selected', 'true')
  })

  it('closes on Escape without letting the key reach the surrounding modal', async () => {
    const documentEscape = vi.fn()
    document.addEventListener('keydown', documentEscape)
    render(<Harness />)
    await userEvent.click(trigger())

    await userEvent.keyboard('{Escape}')

    expect(screen.queryByRole('listbox')).not.toBeInTheDocument()
    expect(documentEscape).not.toHaveBeenCalled()
    document.removeEventListener('keydown', documentEscape)
  })

  it('closes when focus leaves', async () => {
    render(
      <>
        <Harness />
        <button type="button">lain</button>
      </>,
    )
    await userEvent.click(trigger())
    await userEvent.click(screen.getByRole('button', { name: 'lain' }))

    expect(screen.queryByRole('listbox')).not.toBeInTheDocument()
  })
})
