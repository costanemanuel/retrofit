// O piesă trimisă spre „Should I buy it?” din altă pagină (Next best buy, Recreate this look),
// ca să fie analizată fără poză. Se păstrează în sessionStorage până o citește pagina Should I buy it?.
const KEY = 'rf-buycheck-draft'

export function sendToBuyCheck(piece) {
  try {
    sessionStorage.setItem(KEY, JSON.stringify(piece))
  } catch {
    /* fără sessionStorage: pagina pornește normal */
  }
}

export function takeBuyCheckDraft() {
  try {
    const raw = sessionStorage.getItem(KEY)
    sessionStorage.removeItem(KEY)
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}
