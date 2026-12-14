import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { rank } from "@/lib/assets";
import { Perfil } from "@/components/painel/Perfil";
import { Medalha } from "./Medalha";

describe("Medalha", () => {
  it("lê o rank_tier da OpenDota", () => {
    expect(rank(53)?.label).toBe("Lenda 3");
    expect(rank(53)?.icon).toMatch(/rank_icon_5\.png$/);
    expect(rank(53)?.starsIcon).toMatch(/rank_star_3\.png$/);
    expect(rank(80, 120)?.label).toBe("Imortal #120");
    expect(rank(80)?.starsIcon).toBeNull();
    expect(rank(null)).toBeNull();
    expect(rank(0)).toBeNull();
  });

  it("mostra o nome da medalha, ou 'Sem medalha'", () => {
    const { rerender } = render(<Medalha rankTier={64} />);
    expect(screen.getByText("Ancestral 4")).toBeInTheDocument();
    rerender(<Medalha rankTier={null} />);
    expect(screen.getByText("Sem medalha")).toBeInTheDocument();
  });
});

describe("Perfil", () => {
  it("mostra avatar, Dota Plus, medalha e o resumo de vitórias", () => {
    render(
      <Perfil
        position="MID"
        me={{
          steamId64: "1",
          accountId: 34839344,
          profile: {
            personaName: "Fabio",
            avatarUrl: "https://avatars.example/full.jpg",
            rankTier: 53,
            dotaPlus: true,
            wins: 30,
            losses: 20,
            totalMatches: 50,
            winRate: 0.6,
          },
        }}
      />,
    );
    expect(screen.getByRole("heading", { name: "Olá, Fabio" })).toBeInTheDocument();
    expect(screen.getByText("Dota Plus")).toBeInTheDocument();
    expect(screen.getByText("Lenda 3")).toBeInTheDocument();
    expect(screen.getByText(/30 vitórias e 20 derrotas/)).toBeInTheDocument();
    expect(document.querySelector('img[src="https://avatars.example/full.jpg"]')).not.toBeNull();
  });
});
