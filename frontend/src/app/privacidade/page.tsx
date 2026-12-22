import type { Metadata } from "next";
import { Privacidade } from "@/components/privacidade/Privacidade";

export const metadata: Metadata = { title: "Privacidade · Dota 2 Coach" };

export default function PrivacidadePage() {
  return <Privacidade />;
}
