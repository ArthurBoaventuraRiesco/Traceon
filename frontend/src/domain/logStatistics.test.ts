import { expect, it } from 'vitest'
import { summarizeLogs } from './logStatistics'
it('summarizes all four severities and rounds the error rate', () => {
  expect(summarizeLogs([{ timestamp: null, level: 'INFO', message: '' }, { timestamp: null, level: 'ERROR', message: '' }, { timestamp: null, level: 'WARN', message: '' }])).toEqual({ counts: { INFO: 1, WARN: 1, ERROR: 1, DEBUG: 0 }, total: 3, errorPercentage: 33.33 })
})
it('handles an empty analysis without division by zero', () => {
  expect(summarizeLogs([])).toEqual({ counts: { INFO: 0, WARN: 0, ERROR: 0, DEBUG: 0 }, total: 0, errorPercentage: 0 })
})
