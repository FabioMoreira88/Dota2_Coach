import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { rank } from "@/lib/assets";
import { Perfil } from "@/components/painel/Perfil";
import { Medalha } from "./Medalha";

describe("Medalha", () => {
  it("lê o rank_tier da OpenDota", () => {
    expect(rank(53)?.label).toBe("Lenda 3");
    expect(rank(53)?.icon[0]).toMatch(/opendota\.com.*rank_icon_5\.png$/);
    expect(rank(53)?.icon[1]).toMatch(/steamstatic\.com.*rank_icon_5\.png$/);
    expect(rank(53)?.starsIcon[0]).toMatch(/rank_star_3\.png$/);
    expect(rank(80, 120)?.label).toBe("Imortal #120");
    expect(rank(80)?.starsIcon).toEqual([]);
    expect(rank(null)).toBeNull();
    expect(rank(0)).toBeNull();
  });

  it("se a primeira imagem falha tenta a próxima, e sem nenhuma fica o nome", () => {
    render(<Medalha rankTier={45} compact />);
    const first = document.querySelector("img")!;
    expect(first.getAttribute("src")).toMatch(/opendota/);
    fireEvent.error(first);
    expect(document.querySelector("img")!.getAttribute("src")).toMatch(/steamstatic/);
    fireEvent.error(document.querySelector("img")!);
    expect(screen.getByText("Arconte 5")).not.toHaveClass("sr-only");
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
    expect(screen.getByRole("img", { name: "60.0% de vitória" })).toBeInTheDocument();
    expect(screen.getByText("30")).toHaveClass("text-good");
    expect(screen.getByText("20")).toHaveClass("text-bad");
    expect(document.querySelector('img[src="https://avatars.example/full.jpg"]')).not.toBeNull();
  });
});
