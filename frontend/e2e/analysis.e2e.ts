import { test, expect } from '@playwright/test'
import { readFile } from 'node:fs/promises'

const synthetic = [
  ...Array.from({ length: 26 }, (_, i) => '2026-12-01 08:00:00 INFO Started ' + i),
  '2026-12-01 08:01:00 ERROR Timeout database',
  '2026-12-01 08:02:00 ERROR Timeout database',
  '2026-12-01 08:03:00 WARN Slow request',
].join('\n')

test('analyzes, paginates, filters, groups, exports and refreshes history', async ({ page }) => {
  await page.goto('/')
  await expect(page.getByText('API disponível', { exact: true })).toBeVisible()
  const upload = page.getByLabel('Arquivo de log')
  await upload.setInputFiles({ name: 'synthetic.log', mimeType: 'text/plain', buffer: Buffer.from(synthetic) })
  await page.getByRole('button', { name: 'Analisar arquivo' }).click()
  await expect(page.getByText('Análise concluída. 29 registros identificados.')).toBeVisible()
  const records = page.getByRole('region', { name: 'Registros', exact: true })
  await expect(records.getByRole('row')).toHaveCount(26)
  await records.getByRole('button', { name: 'Próxima' }).click()
  await expect(records.getByRole('row')).toHaveCount(5)
  await records.getByLabel('Severidade').selectOption('ERROR')
  await records.getByLabel('Buscar mensagem').fill('TIMEOUT')
  await expect(records.getByRole('row')).toHaveCount(3)
  await expect(records.getByText('2 de 29 registros')).toBeVisible()
  const downloadEvent = page.waitForEvent('download')
  await records.getByRole('button', { name: 'Exportar CSV' }).click()
  const download = await downloadEvent
  expect(download.suggestedFilename()).toBe('traceon-report.csv')
  const csv = await readFile(await download.path(), 'utf8')
  expect(csv).toContain('timestamp,level,message')
  expect(csv.match(/Timeout database/g)).toHaveLength(2)
  expect(csv).not.toContain('Started')
  await page.getByRole('button', { name: 'Identificar erros semelhantes' }).click()
  const groups = page.getByRole('region', { name: 'Agrupamento de erros' })
  await expect(groups.getByText('1 grupos identificados.')).toBeVisible()
  await expect(groups.getByRole('cell', { name: 'Timeout database' })).toBeVisible()
  const history = page.getByRole('region', { name: 'Histórico de análises' })
  await expect(history.getByRole('cell', { name: 'Exportação CSV' }).first()).toBeVisible()
  await expect(history.getByRole('cell', { name: 'Agrupamento de erros' }).first()).toBeVisible()
  await records.getByRole('button', { name: 'Limpar filtros' }).click()
  await expect(records.getByText('29 de 29 registros')).toBeVisible()
})

test('rejects invalid files and reports empty analysis', async ({ page }) => {
  await page.goto('/')
  const upload = page.getByLabel('Arquivo de log')
  const submit = page.getByRole('button', { name: 'Analisar arquivo' })
  await upload.setInputFiles({ name: 'wrong.csv', mimeType: 'text/plain', buffer: Buffer.from('invalid') })
  await expect(page.getByRole('alert').filter({ hasText: 'Selecione um arquivo .log ou .txt.' })).toBeVisible()
  await expect(submit).toBeDisabled()
  await upload.setInputFiles({ name: 'empty.log', mimeType: 'text/plain', buffer: Buffer.alloc(0) })
  await expect(page.getByRole('alert').filter({ hasText: 'O arquivo está vazio.' })).toBeVisible()
  await expect(submit).toBeDisabled()
  await upload.setInputFiles({ name: 'unrecognized.log', mimeType: 'text/plain', buffer: Buffer.from('synthetic unmatched line') })
  await submit.click()
  await expect(page.getByText('Nenhum registro identificado neste arquivo.')).toBeVisible()
})
