import { useEffect, useMemo, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import checklist from '../data/checklist.json'
import { useInspectionApi } from '../hooks/useInspectionApi'
import type { ApiError, Condition, InspectionItem, InspectionStatus, Vehicle } from '../types'

const points = checklist.vehicle_types.CAR
const conditions: Condition[] = ['GOOD', 'MINOR_DAMAGE', 'MAJOR_DAMAGE', 'NOT_INSPECTABLE']

function defaultItems(): InspectionItem[] {
  return points.map((point) => ({ point_code: point.point_code, condition: 'GOOD', note: null, photo_refs: [] }))
}

export function InspectionForm() {
  const { id } = useParams()
  const navigate = useNavigate()
  const api = useInspectionApi()
  const [vehicles, setVehicles] = useState<Vehicle[]>([])
  const [vehicleId, setVehicleId] = useState<number | ''>('')
  const [inspectorName, setInspectorName] = useState('')
  const [hasKey, setHasKey] = useState(true)
  const [items, setItems] = useState<InspectionItem[]>(defaultItems)
  const [version, setVersion] = useState<number | null>(null)
  const [status, setStatus] = useState<InspectionStatus>('DRAFT')
  const [toast, setToast] = useState('')
  const [clientErrors, setClientErrors] = useState<ApiError[]>([])

  const editable = status === 'DRAFT' || status === 'RECHECK'
  const readOnly = !editable
  const errors = [...clientErrors, ...api.errors]
  const errorFor = (field: string) => errors.find((error) => error.field === field)?.reason

  useEffect(() => {
    api.getVehicles().then(setVehicles).catch((error: Error) => setToast(error.message))
    // Initial data load only.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  useEffect(() => {
    if (!id) return
    api.getInspection(id).then((inspection) => {
      setVehicleId(inspection.vehicle_id)
      setInspectorName(inspection.inspector_name)
      setHasKey(inspection.has_key)
      setVersion(inspection.version)
      setStatus(inspection.status)
      const stored = new Map(inspection.items.map((item) => [item.point_code, item]))
      setItems(points.map((point) => stored.get(point.point_code) ?? {
        point_code: point.point_code, condition: 'GOOD', note: null, photo_refs: [],
      }))
    }).catch((error: Error) => setToast(error.message))
    // Load once when route id changes.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [id])

  useEffect(() => {
    if (!toast) return
    const timer = window.setTimeout(() => setToast(''), 4_000)
    return () => window.clearTimeout(timer)
  }, [toast])

  const selectedVehicle = useMemo(() => vehicles.find((vehicle) => vehicle.id === vehicleId), [vehicles, vehicleId])

  function changeHasKey(next: boolean) {
    setHasKey(next)
    if (!next) {
      setItems((current) => current.map((item) => isEngine(item.point_code)
        ? { ...item, condition: 'NOT_INSPECTABLE', note: item.note || 'Kunci tidak tersedia' }
        : item))
    }
  }

  function updateItem(pointCode: string, change: Partial<InspectionItem>) {
    setItems((current) => current.map((item) => item.point_code === pointCode ? { ...item, ...change } : item))
  }

  function validate(): boolean {
    const nextErrors: ApiError[] = []
    if (!vehicleId) nextErrors.push({ field: 'vehicle_id', reason: 'Pilih kendaraan' })
    if (!inspectorName.trim()) nextErrors.push({ field: 'inspector_name', reason: 'Nama inspektur wajib diisi' })
    items.forEach((item) => {
      const field = `items.${item.point_code}`
      if (!hasKey && isEngine(item.point_code) && item.condition !== 'NOT_INSPECTABLE') {
        nextErrors.push({ field, reason: 'ENGINE wajib NOT_INSPECTABLE tanpa kunci' })
      }
      if (item.condition === 'NOT_INSPECTABLE' && !item.note?.trim()) {
        nextErrors.push({ field, reason: 'NOT_INSPECTABLE wajib memiliki catatan' })
      }
      if (item.condition === 'MAJOR_DAMAGE' && item.photo_refs.length === 0) {
        nextErrors.push({ field, reason: 'MAJOR_DAMAGE wajib memiliki foto' })
      }
    })
    setClientErrors(nextErrors)
    return nextErrors.length === 0
  }

  async function save() {
    if (readOnly || !validate() || !vehicleId) return
    try {
      const inspection = version === null
        ? await api.create({ vehicle_id: vehicleId, inspector_name: inspectorName.trim(), has_key: hasKey, items })
        : await api.update(Number(id), { version, inspector_name: inspectorName.trim(), has_key: hasKey, items })
      applyInspection(inspection)
      setToast('Draft berhasil disimpan')
      if (!id) navigate(`/inspections/${inspection.id}`, { replace: true })
    } catch (error) {
      setToast(error instanceof Error ? error.message : 'Gagal menyimpan draft')
    }
  }

  async function submit() {
    if (readOnly || !validate()) return
    try {
      let inspectionId = Number(id)
      if (version === null) {
        if (!vehicleId) return
        const created = await api.create({ vehicle_id: vehicleId, inspector_name: inspectorName.trim(), has_key: hasKey, items })
        inspectionId = created.id
      } else {
        await api.update(inspectionId, { version, inspector_name: inspectorName.trim(), has_key: hasKey, items })
      }
      const inspection = await api.transition(inspectionId, 'SUBMITTED')
      applyInspection(inspection)
      setToast('Inspeksi berhasil disubmit')
      if (!id) navigate(`/inspections/${inspection.id}`, { replace: true })
    } catch (error) {
      setToast(error instanceof Error ? error.message : 'Gagal submit inspeksi')
    }
  }

  function applyInspection(inspection: { id: number; version: number; status: InspectionStatus; items: InspectionItem[] }) {
    setVersion(inspection.version)
    setStatus(inspection.status)
    setItems(inspection.items)
  }

  return <main className="app-shell">
    <header>
      <p className="eyebrow">Vehicle Inspection Service</p>
      <h1>{id ? 'Edit Inspeksi' : 'Inspeksi Baru'}</h1>
      <div className="status-row"><span className={`status status-${status.toLowerCase()}`}>{status}</span>{version && <span>Versi {version}</span>}</div>
    </header>

    {toast && <div className="toast" role="status" aria-live="polite">
      <span>{toast}</span>
      <button type="button" aria-label="Tutup notifikasi" onClick={() => setToast('')}>×</button>
    </div>}
    {readOnly && <div className="locked-notice" role="note">
      {status === 'SUBMITTED'
        ? 'Inspeksi sudah disubmit dan menunggu keputusan supervisor. Data tidak dapat diubah.'
        : 'Inspeksi sudah disetujui dan bersifat final.'}
    </div>}
    <section className="form-card">
      <div className="form-grid">
        <label>Kendaraan
          <select value={vehicleId} disabled={readOnly || Boolean(id)} onChange={(event) => setVehicleId(Number(event.target.value) || '')}>
            <option value="">Pilih kendaraan</option>
            {vehicles.map((vehicle) => <option key={vehicle.id} value={vehicle.id}>{vehicle.plate_number} — {vehicle.brand} {vehicle.model} ({vehicle.year})</option>)}
          </select>
          {errorFor('vehicle_id') && <small className="error">{errorFor('vehicle_id')}</small>}
        </label>
        <label>Nama inspektur
          <input value={inspectorName} disabled={readOnly} onChange={(event) => setInspectorName(event.target.value)} />
          {errorFor('inspector_name') && <small className="error">{errorFor('inspector_name')}</small>}
        </label>
        <label className="toggle"><input type="checkbox" checked={hasKey} disabled={readOnly} onChange={(event) => changeHasKey(event.target.checked)} /> Kunci kendaraan tersedia</label>
      </div>
      {selectedVehicle && <p className="vehicle-note">Tipe checklist: {selectedVehicle.type}</p>}
    </section>

    {checklist.sections.map((section) => <section key={section} className="section-card">
      <h2>{section}</h2>
      <div className="items-grid">
        {points.filter((point) => point.section === section).map((point) => {
          const item = items.find((value) => value.point_code === point.point_code)!
          const lockedEngine = !hasKey && point.section === 'ENGINE'
          return <article key={point.point_code} className="inspection-item">
            <h3>{point.label}</h3><code>{point.point_code}</code>
            <label>Kondisi
              <select value={item.condition} disabled={readOnly || lockedEngine} onChange={(event) => updateItem(point.point_code, { condition: event.target.value as Condition })}>
                {conditions.map((condition) => <option key={condition} value={condition}>{condition}</option>)}
              </select>
            </label>
            <label>Catatan
              <input value={item.note ?? ''} disabled={readOnly} onChange={(event) => updateItem(point.point_code, { note: event.target.value || null })} />
            </label>
            <label>Referensi foto <span>(pisahkan koma)</span>
              <input value={item.photo_refs.join(', ')} disabled={readOnly} onChange={(event) => updateItem(point.point_code, { photo_refs: event.target.value.split(',').map((value) => value.trim()).filter(Boolean) })} />
            </label>
            {errorFor(`items.${point.point_code}`) && <small className="error">{errorFor(`items.${point.point_code}`)}</small>}
          </article>
        })}
      </div>
    </section>)}

    {!readOnly && <footer className="actions"><button className="secondary" disabled={api.loading} onClick={save}>Simpan Draft</button><button disabled={api.loading} onClick={submit}>{api.loading ? 'Memproses…' : 'Submit'}</button></footer>}
  </main>
}

function isEngine(pointCode: string) {
  return pointCode.startsWith('ENG_')
}
