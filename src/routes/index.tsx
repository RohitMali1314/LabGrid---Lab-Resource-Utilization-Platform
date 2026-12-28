import { createFileRoute, Link } from "@tanstack/react-router";
import { ArrowRight, Beaker, CalendarDays, Wrench, BarChart3, ShieldCheck, Boxes, Receipt, CheckCircle2 } from "lucide-react";
import { RoleDemo } from "@/components/role-demo";
import { useAuth, ROLE_HOME } from "@/lib/auth";

export const Route = createFileRoute("/")({ component: Index });

const modules = [
  { icon: Boxes, title: "Equipment inventory", description: "Discover instruments, availability and equipment details in one catalogue." },
  { icon: CalendarDays, title: "Booking & approvals", description: "Reserve lab time, track your requests and manage approval workflows." },
  { icon: Wrench, title: "Maintenance records", description: "Track maintenance activities and equipment operational status." },
  { icon: BarChart3, title: "Utilization analytics", description: "Understand lab usage and identify opportunities to improve resource allocation." },
  { icon: Receipt, title: "Billing & reports", description: "Review resource costs and export reports with authorized roles." },
  { icon: ShieldCheck, title: "Role-based access", description: "Separate student, researcher, technician and administrative workspaces." },
];

function Index() {
  const { user } = useAuth();
  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-7xl items-center justify-between gap-4 px-5 py-4 sm:px-8">
          <Link to="/" className="flex items-center gap-3 font-bold text-xl tracking-tight">
            <span className="grid size-10 place-items-center rounded-xl bg-teal-700 text-white"><Beaker size={22}/></span>LabGrid
          </Link>
          <nav className="flex items-center gap-4 text-sm font-medium">
            <a href="#features" className="hidden text-slate-600 hover:text-teal-700 md:block">Platform</a><a href="#role-demo" className="hidden text-slate-600 hover:text-teal-700 md:block">Role preview</a>
            {user ? <Link to={ROLE_HOME[user.role]} className="rounded-lg bg-teal-700 px-4 py-2.5 text-white">Dashboard</Link> : <>
              <Link to="/login" className="text-slate-700 hover:text-teal-700">Sign in</Link>
              <Link to="/register" className="rounded-lg bg-teal-700 px-4 py-2.5 text-white hover:bg-teal-800">Create demo account</Link>
            </>}
          </nav>
        </div>
      </header>
      <main>
        <section className="bg-[#102b35] text-white">
          <div className="mx-auto grid max-w-7xl items-center gap-12 px-5 py-16 sm:px-8 md:py-24 lg:grid-cols-[1fr_0.9fr]">
            <div>
              <p className="mb-5 text-sm font-semibold tracking-wide text-teal-200">LAB RESOURCE UTILIZATION PLATFORM</p>
              <h1 className="max-w-3xl text-4xl font-bold leading-[1.12] tracking-tight sm:text-6xl">Make every lab resource count.</h1>
              <p className="mt-6 max-w-xl text-lg leading-relaxed text-slate-300">A shared workspace for discovering equipment, booking instrument time, coordinating approvals and understanding laboratory utilization.</p>
              <div className="mt-8 flex flex-wrap items-center gap-3">
                <Link to={user ? ROLE_HOME[user.role] : "/register"} className="inline-flex items-center gap-2 rounded-xl bg-teal-400 px-5 py-3.5 font-semibold text-slate-950 hover:bg-teal-300">{user ? "Open workspace" : "Create student demo account"}<ArrowRight size={19}/></Link>
                <a href="#features" className="rounded-xl border border-slate-500 px-5 py-3.5 font-medium hover:bg-white/10">Explore features</a><a href="#role-demo" className="rounded-xl border border-slate-500 px-5 py-3.5 font-medium hover:bg-white/10">Preview roles</a>
              </div>
              <p className="mt-5 text-sm text-slate-300">Portfolio demo · Sample lab inventory · No real institutional data</p>
            </div>
            <div className="rounded-3xl border border-white/10 bg-white/5 p-5 shadow-2xl backdrop-blur">
              <div className="flex items-center justify-between border-b border-white/10 pb-4">
                <div><p className="text-sm text-slate-300">Example workflow</p><h2 className="mt-1 text-xl font-semibold">From discovery to utilization</h2></div>
                <span className="rounded-full bg-teal-400/15 px-3 py-1.5 text-xs font-medium text-teal-200">Demo</span>
              </div>
              <div className="mt-5 grid gap-3 sm:grid-cols-2">
                {[
                  {name:"Digital oscilloscope", type:"Signal measurement", image:"/equipment/oscilloscope.jpg"},
                  {name:"Digital multimeter", type:"Electrical testing", image:"/equipment/digital-multimeter.jpg"},
                ].map(e=><div key={e.name} className="overflow-hidden rounded-xl bg-white text-slate-900">
                  <div className="grid h-36 place-items-center bg-slate-100"><img src={e.image} alt={e.name} className="h-36 w-full object-contain" loading="lazy"/></div>
                  <div className="p-4"><p className="text-sm font-semibold">{e.name}</p><p className="mt-1 text-xs text-slate-500">{e.type}</p></div>
                </div>)}
              </div>
              <div className="mt-4 grid gap-2 sm:grid-cols-3">
                {["Discover", "Request booking", "Track status"].map(s=><div key={s} className="flex items-center gap-2 rounded-lg bg-white/10 p-3 text-xs"><CheckCircle2 className="size-4 shrink-0 text-teal-300"/>{s}</div>)}
              </div>
            </div>
          </div>
        </section>
        <section id="features" className="mx-auto max-w-7xl scroll-mt-8 px-5 py-16 sm:px-8">
          <h2 className="text-3xl font-bold tracking-tight sm:text-4xl">One platform for the lab lifecycle.</h2>
          <p className="mt-3 max-w-2xl text-slate-600">From finding an instrument to reporting on completed bookings, with workspaces tailored to users' responsibilities.</p>
          <div className="mt-8 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {modules.map(({icon:Icon,title,description})=><article key={title} className="rounded-2xl border border-slate-200 bg-white p-6">
              <div className="mb-5 grid size-12 place-items-center rounded-xl bg-teal-50 text-teal-700"><Icon size={23}/></div>
              <h3 className="font-semibold text-lg">{title}</h3><p className="mt-2 text-sm leading-relaxed text-slate-600">{description}</p>
            </article>)}
          </div>
        </section>
        <RoleDemo />
        <section className="mx-auto max-w-7xl px-5 pb-16 sm:px-8">
          <div className="flex flex-col justify-between gap-5 rounded-2xl bg-white border border-slate-200 p-7 sm:flex-row sm:items-center">
            <div><h2 className="text-xl font-semibold">Explore the student workspace</h2><p className="mt-2 text-sm text-slate-600">Use fictional names and demo data. Elevated roles are assigned by administrators.</p></div>
            <Link to={user ? ROLE_HOME[user.role] : "/register"} className="inline-flex shrink-0 items-center gap-2 rounded-lg bg-teal-700 px-5 py-3 text-sm font-semibold text-white">{user ? "Dashboard" : "Get started"}<ArrowRight size={18}/></Link>
          </div>
        </section>
      </main>
      <footer className="border-t border-slate-200 bg-white"><div className="mx-auto flex max-w-7xl flex-wrap justify-between gap-3 px-5 py-5 text-sm text-slate-500 sm:px-8"><span>LabGrid · Engineering portfolio project by Rohit Mali</span><a href="https://github.com/RohitMali1314/LabGrid---Lab-Resource-Utilization-Platform" target="_blank" rel="noreferrer" className="font-medium text-teal-700">Source on GitHub</a></div></footer>
    </div>
  );
}
