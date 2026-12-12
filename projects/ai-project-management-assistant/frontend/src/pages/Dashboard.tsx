import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api'
import type { WorkItem } from '../types'

type EventRow = { id:number; title:string; actor:string; action:string; time:string }
export default function Dashboard() {
  const [items,setItems]=useState<WorkItem[]>([])
  const [events,setEvents]=useState<EventRow[]>([])
  const [error,setError]=useState(false)
  useEffect(()=>{
    Promise.all([api<WorkItem[]>('/work-items/project/1'),api<EventRow[]>('/events')])
      .then(([rows,history])=>{setItems(rows);setEvents(history)}).catch(()=>setError(true))
  },[])
  if(error) return <p role="alert">Unable to load the site. Sign in again or check the API.</p>
  const sprint=items.filter(i=>i.status!=='Backlog')
  const open=sprint.filter(i=>i.status!=='Done')
  const done=sprint.length-open.length
  const owners=Array.from(new Set(open.map(i=>i.assignee)))
  const percent=Math.round(100*done/Math.max(1,sprint.length))
  const alerts=open.filter(i=>i.priority==='Critical'||i.status==='Review')
  return <>
    <header className="page-header"><div><span className="eyebrow">Project 024 / Austin, TX</span>
      <h2>Eastlake Commons</h2><p>Level 3 office fit-out · Interior close-in</p></div>
      <Link to="/board" className="primary-button">Open board →</Link></header>
    <section className="metric-grid">
      {[[sprint.length,'Sprint items'],[open.filter(i=>i.status==='InProgress').length,'In progress'],
        [open.filter(i=>i.status==='Review').length,'Awaiting review'],[done,'Completed']].map(([n,label])=>
          <div className="metric-card" key={label}><span>{label}</span><strong>{n}</strong></div>)}
    </section>
    <section className="two-column">
      <div className="panel"><div className="card-topline"><h3>Needs attention</h3><span className="eyebrow">{alerts.length} items</span></div>
        {alerts.map(i=><Link key={i.id} to="/board" className="taskrow">
          <div><strong>{i.title}</strong><small>EC-{i.id} · {i.assignee}</small></div>
          <span className={i.priority==='Critical'?'priority critical':'review'}>{i.priority==='Critical'?'Critical':'Review'}</span></Link>)}
        {!alerts.length && <p>All reviews cleared.</p>}
      </div>
      <div className="panel"><div className="card-topline"><h3>Sprint 18</h3><b>{percent}% complete</b></div>
        <progress value={percent} max="100" aria-label="Completion"/>
        <p className="eyebrow">Open work by owner</p>
        {owners.map(name=>{
          const count=open.filter(i=>i.assignee===name).length
          return <div key={name} className="person"><i>{name.split(' ').map(x=>x[0]).join('')||'?'}</i>
            {name||'Unassigned'}<progress value={count} max={Math.max(1,open.length)} aria-label={name}/><b>{count}</b></div>
        })}
      </div>
    </section>
    <section className="panel changes"><h3>Site activity</h3>
      {events.length===0 && <p className="muted">Board moves and new requests will appear here.</p>}
      {events.map(e=><div className="taskrow" key={e.id}><div><strong>{e.title}</strong><small>{e.actor} · {e.action}</small></div>
        <time>{new Date(e.time).toLocaleTimeString([], {hour:'2-digit',minute:'2-digit'})}</time></div>)}
    </section>
  </>
}
