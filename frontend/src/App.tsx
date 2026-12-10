import { Navigate, Route, Routes } from 'react-router-dom'
import { InspectionForm } from './pages/InspectionForm'

export default function App() {
  return <Routes>
    <Route path="/inspections/new" element={<InspectionForm />} />
    <Route path="/inspections/:id" element={<InspectionForm />} />
    <Route path="*" element={<Navigate to="/inspections/new" replace />} />
  </Routes>
}
