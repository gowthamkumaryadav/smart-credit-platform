import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import AppLayout from './components/AppLayout'
import Home from './pages/Home'
import ApplyCard from './pages/ApplyCard'
import ApplicationStatus from './pages/ApplicationStatus'
import Dashboard from './pages/Dashboard'
import Placeholder from './pages/Placeholder'
export default function App() {
  return <BrowserRouter><Routes><Route element={<AppLayout/>}>
    <Route index element={<Home/>}/>
    <Route path="apply" element={<ApplyCard/>}/>
    <Route path="status" element={<ApplicationStatus/>}/>
    <Route path="dashboard" element={<Dashboard/>}/>
    <Route path="pin" element={<Placeholder title="PIN management"/>}/>
    <Route path="*" element={<Navigate to="/" replace/>}/>
  </Route></Routes></BrowserRouter>
}
