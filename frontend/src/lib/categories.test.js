import { describe, expect, it } from 'vitest'
import { distinctCategories } from './categories'

describe('distinctCategories', () => {
  it('returns each category once, sorted, keeping the first spelling', () => {
    const assets = [
      { category: 'Laptop' },
      { category: 'Kamera' },
      { category: 'laptop' },
      { category: ' Audio ' },
      { category: 'Kamera' },
    ]
    expect(distinctCategories(assets)).toEqual(['Audio', 'Kamera', 'Laptop'])
  })

  it('handles an empty list', () => {
    expect(distinctCategories([])).toEqual([])
  })
})
