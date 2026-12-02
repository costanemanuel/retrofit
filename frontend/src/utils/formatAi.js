// Transformă textul AI-ului (Markdown simplu) în HTML sigur.
// Pas 1: escape la tot, ca nimic din răspuns sau din numele hainelor să nu poată injecta HTML.
// Pas 2: abia apoi transformăm Markdown-ul: titluri (##), liste (- / 1.), **bold**, *italic*, `cod`.
const escapeHtml = (text) =>
  text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;')

const inline = (text) =>
  text
    .replace(/`([^`]+)`/g, '<code>$1</code>')
    .replace(/\*\*(.+?)\*\*/g, '<b>$1</b>')
    .replace(/(^|[^*\w])\*(?!\s)([^*]+?)\*(?!\w)/g, '$1<i>$2</i>')

export function formatAiMessage(text) {
  if (!text) return ''
  const lines = escapeHtml(text.trim()).split('\n')
  const html = []
  let list = null // 'ul' | 'ol' | null
  let paragraph = []

  const flushParagraph = () => {
    if (paragraph.length) html.push(`<p>${paragraph.map(inline).join('<br>')}</p>`)
    paragraph = []
  }
  const closeList = () => {
    if (list) html.push(`</${list}>`)
    list = null
  }

  for (const raw of lines) {
    const line = raw.trim()
    const heading = line.match(/^#{1,6}\s+(.*)$/)
    const bullet = line.match(/^(?:[-*•])\s+(.*)$/)
    const numbered = line.match(/^\d+[.)]\s+(.*)$/)

    if (!line) {
      flushParagraph()
      closeList()
    } else if (heading) {
      flushParagraph()
      closeList()
      html.push(`<h4>${inline(heading[1])}</h4>`)
    } else if (bullet || numbered) {
      flushParagraph()
      const type = bullet ? 'ul' : 'ol'
      if (list !== type) {
        closeList()
        html.push(`<${type}>`)
        list = type
      }
      html.push(`<li>${inline((bullet || numbered)[1])}</li>`)
    } else {
      closeList()
      paragraph.push(line)
    }
  }
  flushParagraph()
  closeList()
  return html.join('')
}
