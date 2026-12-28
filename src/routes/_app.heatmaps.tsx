import { createFileRoute } from "@tanstack/react-router";
import { Flame, TrendingUp } from "lucide-react";
import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import { PageHeader } from "@/components/page-header";
import { ChartCard } from "@/components/chart-card";
import { HeatmapGrid } from "@/components/heatmap-grid";
import {
  Tabs,
  TabsContent,
  TabsList,
  TabsTrigger,
} from "@/components/ui/tabs";
import { useApi } from "@/hooks/use-api";
import {
  getDailyHeatmap,
  getBookingDensityHeatmap,
  getDepartmentHeatmap,
  getEquipmentHeatmap,
  getHourlyHeatmap,
  getMonthlyHeatmapCells,
  type HeatmapCell,
} from "@/services/heatmapService";
import { ErrorState, LoadingState } from "@/components/async-state";

export const Route = createFileRoute("/_app/heatmaps")({
  component: HeatmapsPage,
  head: () => ({
    meta: [
      { title: "Heatmaps · LabGrid" },
      {
        name: "description",
        content: "Hourly, daily, weekly and monthly booking heatmaps with peak-hours analysis.",
      },
    ],
  }),
});

const HOURS = Array.from({length:24}, (_, h) => String(h).padStart(2,"0")+":00");
const DAYS = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"];

function HeatmapsPage() {
  const hourly = useApi<HeatmapCell[]>(getHourlyHeatmap, []);
  const daily = useApi<HeatmapCell[]>(getDailyHeatmap, []);
  const equip = useApi<HeatmapCell[]>(getEquipmentHeatmap, []);
  const dept = useApi<HeatmapCell[]>(getDepartmentHeatmap, []);
  const density = useApi<HeatmapCell[]>(getBookingDensityHeatmap, []);
  const monthly = useApi<HeatmapCell[]>(getMonthlyHeatmapCells, []);

  // Derive peak hours from hourly matrix.
  const peakByHour = new Map<string, number>();
  (hourly.data ?? []).forEach((c) => {
    peakByHour.set(c.y, (peakByHour.get(c.y) ?? 0) + c.value);
  });
  const peakRows = Array.from(peakByHour.entries())
    .map(([hour, value]) => ({ hour, value }))
    .sort((a, b) => a.hour.localeCompare(b.hour));

  return (
    <div className="space-y-6">
      <PageHeader
        title="Booking Heatmaps"
        description="Visualise demand density across time, equipment and departments."
      />

      <Tabs defaultValue="temporal" className="space-y-6">
        <TabsList className="grid w-full max-w-md grid-cols-3">
          <TabsTrigger value="temporal">Temporal</TabsTrigger>
          <TabsTrigger value="resource">Resource</TabsTrigger>
          <TabsTrigger value="peaks">Peaks</TabsTrigger>
        </TabsList>

        <TabsContent value="temporal" className="space-y-6">
          <div className="grid gap-6 lg:grid-cols-2">
            <section className="rounded-xl border bg-card p-5">
              <header className="mb-4 flex items-center justify-between">
                <div>
                  <h3 className="font-semibold">Hourly Heatmap</h3>
                  <p className="text-xs text-muted-foreground">Approved, active and completed booking starts by hour × day</p>
                </div>
                <Flame className="h-4 w-4 text-muted-foreground" />
              </header>
              {hourly.loading ? (
                <LoadingState />
              ) : hourly.error ? <ErrorState message={hourly.error} onRetry={hourly.reload} /> : (
                <HeatmapGrid cells={hourly.data ?? []} xLabels={DAYS} yLabels={HOURS} />
              )}
            </section>
            <section className="rounded-xl border bg-card p-5">
              <header className="mb-4">
                <h3 className="font-semibold">Daily Heatmap</h3>
                <p className="text-xs text-muted-foreground">Booking starts by weekday × week of this month</p>
              </header>
              {daily.loading ? (
                <LoadingState />
              ) : daily.error ? <ErrorState message={daily.error} onRetry={daily.reload} /> : (
                <HeatmapGrid cells={daily.data ?? []} />
              )}
            </section>
            <section className="rounded-xl border bg-card p-5">
              <header className="mb-4">
                <h3 className="font-semibold">Monthly Heatmap</h3>
                <p className="text-xs text-muted-foreground">Bookings by day × month</p>
              </header>
              {monthly.loading ? (
                <LoadingState />
              ) : monthly.error ? <ErrorState message={monthly.error} onRetry={monthly.reload} /> : (
                <HeatmapGrid cells={monthly.data ?? []} />
              )}
            </section>

          </div>
        </TabsContent>

        <TabsContent value="resource" className="space-y-6">
          <div className="grid gap-6 lg:grid-cols-2">
            <section className="rounded-xl border bg-card p-5">
              <header className="mb-4">
                <h3 className="font-semibold">Equipment Heatmap</h3>
                <p className="text-xs text-muted-foreground">
                  Utilisation intensity per equipment
                </p>
              </header>
              {equip.loading ? (
                <LoadingState />
              ) : equip.error ? <ErrorState message={equip.error} onRetry={equip.reload} /> : (
                <HeatmapGrid cells={equip.data ?? []} />
              )}
            </section>
            <section className="rounded-xl border bg-card p-5">
              <header className="mb-4">
                <h3 className="font-semibold">Department Heatmap</h3>
                <p className="text-xs text-muted-foreground">Load spread across departments</p>
              </header>
              {dept.loading ? (
                <LoadingState />
              ) : dept.error ? <ErrorState message={dept.error} onRetry={dept.reload} /> : (
                <HeatmapGrid cells={dept.data ?? []} />
              )}
            </section>
            <section className="rounded-xl border bg-card p-5 lg:col-span-2">
              <header className="mb-4">
                <h3 className="font-semibold">Booking Density Heatmap</h3>
                <p className="text-xs text-muted-foreground">
                  Booking counts by equipment × hour of day
                </p>
              </header>
              {density.loading ? <LoadingState /> : density.error ? <ErrorState message={density.error} onRetry={density.reload} /> : <HeatmapGrid cells={density.data ?? []} emptyDescription="No active or completed booking activity yet." />}
            </section>
          </div>
        </TabsContent>

        <TabsContent value="peaks" className="space-y-6">
          <ChartCard
            title="Peak Hours Analysis"
            description="Aggregate booking volume across the day"
          >
            {hourly.error ? <ErrorState message={hourly.error} onRetry={hourly.reload}/> : hourly.loading ? <LoadingState/> : peakRows.length === 0 ? (
              <div className="flex h-full items-center justify-center">
                <div className="text-center">
                  <TrendingUp className="mx-auto mb-2 h-6 w-6 text-muted-foreground" />
                  <p className="text-sm font-medium">No peak data yet</p>
                  <p className="text-xs text-muted-foreground">
                    Booking activity will appear when reservations are approved.
                  </p>
                </div>
              </div>
            ) : (
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={peakRows}>
                  <CartesianGrid strokeDasharray="3 3" opacity={0.3} />
                  <XAxis dataKey="hour" fontSize={12} />
                  <YAxis fontSize={12} />
                  <Tooltip />
                  <Bar
                    dataKey="value"
                    fill="var(--color-chart-2)"
                    radius={[6, 6, 0, 0]}
                  />
                </BarChart>
              </ResponsiveContainer>
            )}
          </ChartCard>
        </TabsContent>
      </Tabs>
    </div>
  );
}
