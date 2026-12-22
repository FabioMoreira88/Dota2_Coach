import type { Metadata } from "next";
import { Admin } from "@/components/admin/Admin";

export const metadata: Metadata = { title: "Administração · Dota 2 Coach", robots: { index: false } };

export default function AdminPage() {
  return <Admin />;
}
