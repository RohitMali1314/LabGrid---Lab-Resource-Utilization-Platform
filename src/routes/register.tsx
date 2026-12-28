import { createFileRoute, Link, useNavigate } from "@tanstack/react-router";
import { useState } from "react";
import { toast } from "sonner";
import { AuthShell } from "@/components/auth-shell";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { useAuth, ROLE_LABEL, type Role } from "@/lib/auth";
import { apiErrorMessage } from "@/services/api";
import { Loader2, ShieldCheck } from "lucide-react";

export const Route = createFileRoute("/register")({
  component: Register,
  validateSearch: (s: Record<string, unknown>): { asset?: string } => ({ asset: typeof s.asset === "string" && /^[A-Za-z0-9_-]{1,80}$/.test(s.asset) ? s.asset : undefined }),
  head: () => ({meta:[{title:"Create account | LabGrid"}]}),
});
function Register() {
  const { register } = useAuth();
  const navigate = useNavigate();
  const { asset } = Route.useSearch();
  const [firstName,setFirstName] = useState("");
  const [lastName,setLastName] = useState("");
  const [email,setEmail] = useState("");
  const [password,setPassword] = useState("");
  const [confirm,setConfirm] = useState("");
  const [busy,setBusy] = useState(false);
  const [role, setRole] = useState<Role>("STUDENT");
  const needsApproval = role !== "STUDENT" && role !== "RESEARCHER";
  async function submit(e: React.FormEvent) {
    e.preventDefault();
    if (password.length < 8 || new TextEncoder().encode(password).length > 72) return toast.error("Use a password of 8–72 bytes.");
    if (password !== confirm) return toast.error("Passwords do not match.");
    setBusy(true);
    try { const result = await register({firstName:firstName.trim(), lastName:lastName.trim(),email:email.trim(),password,requestedRole:role});
      toast.success(needsApproval ? `Account created. ${ROLE_LABEL[role]} access is pending approval; sign in with Student access for now.` : `${ROLE_LABEL[result.role ?? role]} account created. Sign in to LabGrid.`);
      navigate({to:"/login",search:{asset},replace:true});
    } catch(err) { toast.error(apiErrorMessage(err,"Registration failed")); } finally {setBusy(false);}
  }
  return <AuthShell title="Create an account" subtitle="Choose your role and access your LabGrid workspace.">
    <form onSubmit={submit} className="space-y-4">
      <div className="space-y-2"><Label htmlFor="account-role">Account role</Label>
        <select id="account-role" value={role} disabled={busy} onChange={e=>setRole(e.target.value as Role)} className="h-10 w-full rounded-md border border-input bg-background px-3 text-sm text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring" required>
          {(Object.keys(ROLE_LABEL) as Role[]).map(r=><option key={r} value={r}>{ROLE_LABEL[r]}{r !== "STUDENT" && r !== "RESEARCHER" ? " — approval required" : ""}</option>)}
        </select>
        <div className="flex items-start gap-2 rounded-lg border bg-muted/40 p-3 text-xs"><ShieldCheck className="mt-0.5 size-4 shrink-0 text-primary"/><p className="text-muted-foreground">{needsApproval ? "Your account will have Student access until a system administrator verifies your identity and approves the requested role." : "Create an account with the selected role. This public workspace uses sample lab data; use a unique password and avoid sensitive institution information."}</p></div>
      </div>
      <div className="grid grid-cols-2 gap-3">
        <div className="space-y-2"><Label htmlFor="fn">First name</Label><Input id="fn" required maxLength={60} value={firstName} onChange={e=>setFirstName(e.target.value)}/></div>
        <div className="space-y-2"><Label htmlFor="ln">Last name</Label><Input id="ln" required maxLength={60} value={lastName} onChange={e=>setLastName(e.target.value)}/></div>
      </div>
      <div className="space-y-2"><Label htmlFor="email">Email address</Label><Input id="email" type="email" required autoComplete="email" maxLength={200} placeholder="student@example.com" value={email} onChange={e=>setEmail(e.target.value)}/></div>
      <div className="space-y-2"><Label htmlFor="password">Password</Label><Input id="password" type="password" autoComplete="new-password" minLength={8} required value={password} onChange={e=>setPassword(e.target.value)}/></div>
      <div className="space-y-2"><Label htmlFor="confirm">Confirm password</Label><Input id="confirm" type="password" autoComplete="new-password" required value={confirm} onChange={e=>setConfirm(e.target.value)}/></div>
      <Button className="w-full" disabled={busy} type="submit">{busy&&<Loader2 className="mr-2 size-4 animate-spin"/>} {busy?"Creating account…":needsApproval ? "Create account & request role" : "Create account"}</Button>
      {busy&&<p className="text-xs text-muted-foreground">Checking server readiness before creating your account. Please keep this page open.</p>}
      <p className="text-center text-sm text-muted-foreground">Already registered? <Link to="/login" search={{asset}} className="font-medium text-primary hover:underline">Sign in</Link></p>
    </form>
  </AuthShell>;
}
