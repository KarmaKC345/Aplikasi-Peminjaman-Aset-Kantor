import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { assetApi } from '../../api/endpoints'
import AssetFormModal from './AssetFormModal'

vi.mock('../../api/endpoints', () => ({
  assetApi: { create: vi.fn(), update: vi.fn() },
}))

const CATEGORIES = ['Audio', 'Kamera', 'Laptop']

function renderForm(props = {}) {
  const onSaved = vi.fn()
  render(<AssetFormModal categories={CATEGORIES} onClose={() => {}} onSaved={onSaved} {...props} />)
  return { onSaved }
}

async function fillRequired() {
  await userEvent.type(screen.getByLabelText('Kode aset', { exact: false }), 'MON-001')
  await userEvent.type(screen.getByLabelText('Nama aset', { exact: false }), 'Monitor LG 27"')
}

const categoryControl = () => screen.getByLabelText('Kategori', { exact: false })

async function chooseCategory(label) {
  await userEvent.click(categoryControl())
  await userEvent.click(screen.getByRole('option', { name: label }))
}

describe('AssetFormModal category dropdown', () => {
  beforeEach(() => assetApi.create.mockImplementation(async (payload) => ({ id: 1, ...payload })))
  afterEach(() => vi.clearAllMocks())

  it('offers existing categories plus a way to add a new one', async () => {
    renderForm()
    expect(categoryControl()).toHaveTextContent('Pilih kategori')

    await userEvent.click(categoryControl())

    const list = screen.getByRole('listbox')
    expect(within(list).getAllByRole('option').map((o) => o.textContent)).toEqual([
      'Audio', 'Kamera', 'Laptop', '+ Kategori baru…',
    ])
  })

  it('saves the category chosen from the dropdown', async () => {
    const { onSaved } = renderForm()
    await fillRequired()
    await chooseCategory('Kamera')
    expect(categoryControl()).toHaveTextContent('Kamera')

    await userEvent.click(screen.getByRole('button', { name: 'Simpan' }))

    await waitFor(() => expect(onSaved).toHaveBeenCalled())
    expect(assetApi.create).toHaveBeenCalledWith(expect.objectContaining({ category: 'Kamera' }))
  })

  it('requires a category to be chosen', async () => {
    renderForm()
    await fillRequired()

    await userEvent.click(screen.getByRole('button', { name: 'Simpan' }))

    expect(await screen.findByText('Kategori wajib diisi')).toBeInTheDocument()
    expect(categoryControl()).toHaveAttribute('aria-invalid', 'true')
    expect(assetApi.create).not.toHaveBeenCalled()
  })

  it('switches to a text field to add a new category, and back', async () => {
    const { onSaved } = renderForm()
    await fillRequired()

    await chooseCategory('+ Kategori baru…')
    expect(categoryControl().tagName).toBe('INPUT')
    expect(categoryControl()).toHaveFocus()

    await userEvent.click(screen.getByRole('button', { name: 'Pilih dari daftar' }))
    expect(categoryControl()).toHaveAttribute('role', 'combobox')

    await chooseCategory('+ Kategori baru…')
    await userEvent.type(categoryControl(), 'Monitor')
    await userEvent.click(screen.getByRole('button', { name: 'Simpan' }))

    await waitFor(() => expect(onSaved).toHaveBeenCalled())
    expect(assetApi.create).toHaveBeenCalledWith(expect.objectContaining({ category: 'Monitor' }))
  })

  it('shows the text field straight away when no category exists yet', () => {
    renderForm({ categories: [] })
    expect(categoryControl().tagName).toBe('INPUT')
    expect(screen.queryByRole('button', { name: 'Pilih dari daftar' })).not.toBeInTheDocument()
  })

  it('preselects the current category when editing', async () => {
    renderForm({ asset: { id: 3, code: 'CAM-002', name: 'Canon', category: 'Kamera', status: 'UNAVAILABLE' } })
    expect(categoryControl()).toHaveTextContent('Kamera')

    await userEvent.click(categoryControl())
    expect(screen.getByRole('option', { name: /Kamera/ })).toHaveAttribute('aria-selected', 'true')
  })

  it('saves the availability chosen from the status dropdown', async () => {
    const { onSaved } = renderForm()
    await fillRequired()
    await chooseCategory('Kamera')
    const status = screen.getByLabelText('Status ketersediaan', { exact: false })
    expect(status).toHaveTextContent('Tersedia')

    await userEvent.click(status)
    await userEvent.click(screen.getByRole('option', { name: 'Tidak tersedia' }))
    await userEvent.click(screen.getByRole('button', { name: 'Simpan' }))

    await waitFor(() => expect(onSaved).toHaveBeenCalled())
    expect(assetApi.create).toHaveBeenCalledWith(expect.objectContaining({ status: 'UNAVAILABLE' }))
  })
})
