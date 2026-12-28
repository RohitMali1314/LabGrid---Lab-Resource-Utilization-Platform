import { useEffect, useState } from "react";
import QRCode from "qrcode";
import { QrCode } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle, DialogTrigger } from "@/components/ui/dialog";
import type { Equipment } from "@/services/equipmentService";

/** Local QR generation; no equipment data is sent to a third-party QR service. */
export function EquipmentQr({ equipment }: { equipment: Equipment }) {
  const [open, setOpen] = useState(false);
  const [url, setUrl] = useState("");
  const [image, setImage] = useState("");
  const [error, setError] = useState(false);
  const key = equipment.serialNo || String(equipment.equipmentId);
  useEffect(() => {
    if (!open) return;
    let active = true;
    const link = new URL("/equipment", window.location.origin);
    link.searchParams.set("asset", key);
    setUrl(link.href); setImage(""); setError(false);
    QRCode.toDataURL(link.href, { width: 320, margin: 4, errorCorrectionLevel: "M" })
      .then((data) => { if (active) setImage(data); })
      .catch(() => { if (active) setError(true); });
    return () => { active = false; };
  }, [open, key]);
  return <Dialog open={open} onOpenChange={setOpen}>
    <DialogTrigger asChild><Button variant="outline" size="icon" aria-label={"QR code for " + equipment.equipmentName}><QrCode className="size-4"/></Button></DialogTrigger>
    <DialogContent className="max-w-sm">
      <DialogHeader><DialogTitle>{equipment.equipmentName}</DialogTitle><DialogDescription>Asset {key} · Scan to open this equipment in LabGrid. Sign in if prompted.</DialogDescription></DialogHeader>
      {image ? <img src={image} alt={"QR code linked to " + equipment.equipmentName} className="mx-auto w-64 rounded-md bg-white"/> : <p className="text-center text-sm text-muted-foreground">{error ? "Unable to generate QR code." : "Generating QR code…"}</p>}
      <div className="flex flex-wrap justify-center gap-2">
        {image && <Button asChild><a href={image} download={"LabGrid-"+key+".png"}>Download PNG</a></Button>}
        {url && <Button asChild variant="outline"><a href={url}>Open equipment</a></Button>}
      </div>
    </DialogContent>
  </Dialog>;
}
