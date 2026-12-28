import { useState } from "react";
import { ArrowRight, CalendarDays, Boxes, ShieldCheck, ClipboardCheck, BarChart3, Wrench, Receipt, Users } from "lucide-react";

const roles = [
  { name:"Student", icon:CalendarDays, detail:"Discover instruments and reserve lab time.", tasks:["Browse catalogue","Request equipment booking","Track upcoming sessions"], metric:"My booking queue", rows:["Pending approval","Approved reservation","Completed session"] },
  { name:"Researcher", icon:Boxes, detail:"Plan experiments and coordinate instrument access.", tasks:["Find research instruments","Reserve experiment time","Review booking history"], metric:"Experiment schedule", rows:["Sample analysis","Instrument reservation","Completed experiment"] },
  { name:"Lab technician", icon:Wrench, detail:"Keep the lab operational and equipment ready.", tasks:["Monitor equipment status","Record maintenance","Start and complete sessions"], metric:"Equipment readiness", rows:["Service due","Equipment ready","Session in progress"] },
  { name:"Lab manager", icon:ClipboardCheck, detail:"Coordinate reservations and manage resources.", tasks:["Review booking requests","Manage lab inventory","Monitor utilization"], metric:"Booking approvals", rows:["Review request","Check availability","Confirm booking"] },
  { name:"Department head", icon:BarChart3, detail:"Monitor departmental resource usage.", tasks:["Review department analytics","Oversee booking approvals","Export reports"], metric:"Department performance", rows:["Usage trend","Equipment demand","Report export"] },
  { name:"Institution admin", icon:Receipt, detail:"Oversee institution-level governance and billing.", tasks:["Manage institution users","Review billing and costs","Monitor resources"], metric:"Institution operations", rows:["Resource allocation","Invoice review","User administration"] },
  { name:"System admin", icon:ShieldCheck, detail:"Manage platform-wide governance.", tasks:["Manage roles and users","Oversee institution setup","Audit platform activity"], metric:"System overview", rows:["Role assignment","Institution settings","Operational review"] },
];
export function RoleDemo() {
  const [active,setActive] = useState(0);
  const role=roles[active], Icon=role.icon;
  return <section id="role-demo" className="mx-auto max-w-7xl scroll-mt-8 px-5 pb-16 sm:px-8">
    <div className="mb-6 flex flex-wrap items-end justify-between gap-3"><div><h2 className="text-3xl font-bold tracking-tight">Explore every role.</h2><p className="mt-2 text-slate-600">Interactive role preview · Illustrative workflow, not access to staff accounts.</p></div><span className="rounded-full bg-teal-50 px-3 py-1.5 text-xs font-semibold text-teal-800">No sign-in required</span></div>
    <div className="grid overflow-hidden rounded-2xl border border-slate-200 bg-white lg:grid-cols-[245px_1fr]">
      <div className="space-y-1 border-b border-slate-200 bg-slate-50 p-3 lg:border-b-0 lg:border-r">{roles.map((r,i)=><button key={r.name} type="button" aria-pressed={active===i} onClick={()=>setActive(i)} className={"flex w-full items-center gap-3 rounded-lg px-3 py-2.5 text-left text-sm font-medium "+(active===i?"bg-teal-700 text-white":"text-slate-700 hover:bg-slate-100")}><r.icon size={17}/>{r.name}</button>)}</div>
      <div className="p-5 sm:p-8"><div className="flex items-center gap-3"><span className="grid size-11 place-items-center rounded-xl bg-teal-50 text-teal-700"><Icon size={23}/></span><div><h3 className="text-xl font-semibold">{role.name} workspace</h3><p className="text-sm text-slate-500">{role.detail}</p></div></div>
        <div className="mt-6 grid gap-3 sm:grid-cols-3">{role.tasks.map(t=><div key={t} className="flex items-center gap-2 rounded-xl border border-slate-200 p-4 text-sm font-medium"><ArrowRight className="size-4 shrink-0 text-teal-700"/>{t}</div>)}</div>
        <div className="mt-5 rounded-xl border border-slate-200 p-4"><h4 className="font-semibold">{role.metric}</h4><p className="mb-3 text-xs text-slate-500">Example workflow only</p>{role.rows.map((row,i)=><div key={row} className="flex items-center justify-between gap-2 border-t border-slate-100 py-3 text-sm"><span>{row}</span><span className="rounded-full bg-slate-100 px-2 py-1 text-xs text-slate-600">Step {i+1}</span></div>)}</div>
      </div>
    </div>
  </section>;
}
