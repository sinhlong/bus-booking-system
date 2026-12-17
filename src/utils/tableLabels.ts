// Gives every table cell a data-label with its column name (taken from the table header).
// On phones, app-fixes.css shows each row as a card using these labels ("CUSTOMER  Sok Dara").
// Runs automatically whenever a table appears or changes, so pages need no changes.

function labelTable(table: HTMLTableElement) {
  const headers = Array.from(table.querySelectorAll('thead th')).map(
    (th) => (th.textContent || '').replace(/\s+/g, ' ').trim(),
  )
  if (!headers.length) return
  table.querySelectorAll('tbody tr').forEach((row) => {
    Array.from(row.children).forEach((cell, i) => {
      const label = headers[i] || ''
      if (cell.getAttribute('data-label') !== label) cell.setAttribute('data-label', label)
    })
  })
}

function labelAll() {
  document.querySelectorAll('table').forEach((t) => labelTable(t as HTMLTableElement))
}

export function startTableLabels() {
  let scheduled = false
  const run = () => {
    scheduled = false
    labelAll()
  }
  new MutationObserver(() => {
    if (!scheduled) {
      scheduled = true
      requestAnimationFrame(run)
    }
  }).observe(document.body, { childList: true, subtree: true })
  labelAll()
}
