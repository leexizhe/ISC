// Mirrors SingaporeIdValidator on the backend. M-series FINs are format-checked only.
const WEIGHTS = [2, 7, 6, 5, 4, 3, 2]
const ST = 'JZIHGFEDCBA'
const FG = 'XWUTRQPNMLK'

function checksumOk(id: string): boolean {
  const v = id.trim().toUpperCase()
  if (!/^[STFGM]\d{7}[A-Z]$/.test(v)) return false
  const prefix = v[0]
  if (prefix === 'M') return true
  let sum = 0
  for (let i = 0; i < 7; i++) sum += Number(v[i + 1]) * WEIGHTS[i]
  if (prefix === 'T' || prefix === 'G') sum += 4
  const table = prefix === 'S' || prefix === 'T' ? ST : FG
  return v[8] === table[sum % 11]
}

export const isValidNric = (id: string) => /^[ST]/i.test(id.trim()) && checksumOk(id)
export const isValidFin = (id: string) => /^[FGM]/i.test(id.trim()) && checksumOk(id)
