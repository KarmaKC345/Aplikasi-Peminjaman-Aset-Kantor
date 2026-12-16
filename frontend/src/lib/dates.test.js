import { describe, expect, it } from 'vitest'
import { formatDate, rangesOverlap, todayIso } from './dates'

describe('rangesOverlap (inclusive, same rule as the backend)', () => {
  it.each([
    ['2026-12-20', '2026-12-22', true, 'inside'],
    ['2026-12-18', '2026-12-19', true, 'touches the first day'],
    ['2026-12-23', '2026-12-25', true, 'touches the last day'],
    ['2026-12-10', '2026-12-30', true, 'wraps the whole range'],
    ['2026-12-15', '2026-12-18', false, 'ends the day before'],
    ['2026-12-24', '2026-12-26', false, 'starts the day after'],
  ])('%s..%s vs 19..23 → %s (%s)', (start, end, expected) => {
    expect(rangesOverlap(start, end, '2026-12-19', '2026-12-23')).toBe(expected)
  })
})

describe('todayIso', () => {
  it('uses the office time zone, not UTC', () => {
    // 20:00 UTC on the 16th is already 03:00 on the 17th in Jakarta.
    expect(todayIso(new Date('2026-12-16T20:00:00Z'))).toBe('2026-12-17')
  })
})

describe('formatDate', () => {
  it('does not shift the day', () => {
    expect(formatDate('2026-12-01')).toMatch(/^1 /)
    expect(formatDate(null)).toBe('-')
  })
})
