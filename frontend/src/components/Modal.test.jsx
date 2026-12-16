import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import Modal from './Modal'

function renderModal(onClose = vi.fn()) {
  render(
    <>
      <button type="button">di belakang modal</button>
      <Modal title="Uji" onClose={onClose} footer={<button type="button">Simpan</button>}>
        <input aria-label="Nama" />
      </Modal>
    </>,
  )
  return onClose
}

describe('Modal', () => {
  it('moves focus into the dialog when it opens', () => {
    renderModal()
    expect(screen.getByLabelText('Nama')).toHaveFocus()
  })

  it('keeps Tab and Shift+Tab inside the dialog', async () => {
    renderModal()
    const close = screen.getByRole('button', { name: 'Tutup' })
    const save = screen.getByRole('button', { name: 'Simpan' })

    save.focus()
    await userEvent.tab()
    expect(close).toHaveFocus() // dari elemen terakhir kembali ke yang pertama

    await userEvent.tab({ shift: true })
    expect(save).toHaveFocus() // dari elemen pertama mundur ke yang terakhir
    expect(screen.getByRole('button', { name: 'di belakang modal' })).not.toHaveFocus()
  })

  it('closes on Escape', async () => {
    const onClose = renderModal()
    await userEvent.keyboard('{Escape}')
    expect(onClose).toHaveBeenCalledTimes(1)
  })
})
