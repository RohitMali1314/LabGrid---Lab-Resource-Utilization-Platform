import { useState } from "react";
import { addDays, addMonths, endOfMonth, endOfWeek, format, isSameDay, isSameMonth, startOfDay, startOfMonth, startOfWeek } from "date-fns";
import { ChevronLeft, ChevronRight } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import { cn } from "@/lib/utils";
import type { Booking } from "@/services/bookingService";

export function BookingCalendar({ bookings, names }: { bookings: Booking[]; names: Map<number, string> }) {
  const [month, setMonth] = useState(() => startOfMonth(new Date()));
  const [selected, setSelected] = useState(() => startOfDay(new Date()));
  const start = startOfWeek(startOfMonth(month), { weekStartsOn: 1 });
  const end = endOfWeek(endOfMonth(month), { weekStartsOn: 1 });
  const days: Date[] = [];
  for (let day = start; day <= end; day = addDays(day, 1)) days.push(day);
  const forDay = (day: Date) => bookings.filter(b => {
    const from = new Date(b.startTime), to = new Date(b.endTime);
    return from < addDays(startOfDay(day), 1) && to > startOfDay(day);
  }).sort((a,b) => a.startTime.localeCompare(b.startTime));
  const changeMonth = (delta: number) => { const next = addMonths(month, delta); setMonth(next); setSelected(next); };
  return <section className="rounded-xl border bg-card p-4 sm:p-6">
    <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
      <div><h3 className="text-lg font-semibold">{format(month,"MMMM yyyy")}</h3><p className="text-xs text-muted-foreground">Select a day to inspect its reservations.</p></div>
      <div className="flex items-center gap-1">
        <Button variant="outline" size="icon" aria-label="Previous month" onClick={() => changeMonth(-1)}><ChevronLeft className="size-4"/></Button>
        <Button variant="outline" size="sm" onClick={() => { const today=new Date(); setMonth(startOfMonth(today));setSelected(startOfDay(today)); }}>Today</Button>
        <Button variant="outline" size="icon" aria-label="Next month" onClick={() => changeMonth(1)}><ChevronRight className="size-4"/></Button>
      </div>
    </div>
    <div className="grid grid-cols-7 gap-1">
      {["Mon","Tue","Wed","Thu","Fri","Sat","Sun"].map(d => <div key={d} className="py-2 text-center text-xs text-muted-foreground">{d}</div>)}
      {days.map(day => { const count = forDay(day).length; return <button key={format(day,"yyyy-MM-dd")} type="button" aria-pressed={isSameDay(day,selected)} aria-label={format(day,"PPP")+": "+count+" reservations"} onClick={() => {setSelected(day); if (!isSameMonth(day,month)) setMonth(startOfMonth(day));}} className={cn("min-h-14 rounded-lg border p-1 text-center text-xs hover:bg-muted focus-visible:ring-2 focus-visible:ring-ring sm:min-h-20 sm:p-2",isSameDay(day,selected) && "border-primary bg-primary/10",!isSameMonth(day,month) && "opacity-50")}>
        <span className={cn("block font-medium",isSameDay(day,new Date()) && "text-primary")}>{format(day,"d")}</span>
        {count > 0 && <span className="mt-1 inline-block rounded-full bg-primary/15 px-2 py-0.5 text-xs font-medium text-primary">{count}</span>}
      </button>; })}
    </div>
    <div className="mt-5 border-t pt-4"><h4 className="mb-3 text-sm font-semibold">{format(selected,"EEEE, MMMM d")}</h4>
      {forDay(selected).length === 0 ? <p className="text-sm text-muted-foreground">No matching reservations.</p> : <div className="space-y-2">{forDay(selected).map(b => <div key={b.id} className="flex flex-wrap items-center justify-between gap-2 rounded-lg border p-3">
        <div><p className="text-sm font-medium">{names.get(b.equipmentId) ?? "Asset #"+b.equipmentId}</p><p className="text-xs text-muted-foreground">{format(new Date(b.startTime),"MMM d, HH:mm")} – {format(new Date(b.endTime),"MMM d, HH:mm")}</p></div><Badge variant="secondary">{b.status.replace(/_/g," ")}</Badge>
      </div>)}</div>}
    </div>
  </section>;
}
