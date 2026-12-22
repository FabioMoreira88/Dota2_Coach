package com.dota2coach.collector.service;

import com.dota2coach.collector.client.opendota.OpenDotaClient;
import com.dota2coach.collector.client.valve.ValveDatafeedClient;
import com.dota2coach.collector.dto.opendota.OpenDotaHeroConstant;
import com.dota2coach.collector.dto.opendota.OpenDotaItemConstant;
import com.dota2coach.collector.dto.valve.ValveAbility;
import com.dota2coach.collector.dto.valve.ValveHeroData;
import com.dota2coach.collector.dto.valve.ValveHeroList;
import com.dota2coach.collector.dto.valve.ValveItemList;
import com.dota2coach.collector.support.DatafeedText;
import com.dota2coach.core.exception.ExternalServiceUnavailableException;
import com.dota2coach.core.model.game.AbilityValue;
import com.dota2coach.core.model.game.HeroAbility;
import com.dota2coach.core.model.game.HeroBaseStats;
import com.dota2coach.core.model.game.HeroCard;
import com.dota2coach.core.model.game.HeroDetail;
import com.dota2coach.core.model.game.HeroTalent;
import com.dota2coach.core.model.game.ItemCard;
import com.dota2coach.core.model.game.ItemDetail;
import com.github.benmanes.caffeine.cache.Cache;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Dados da aba Jogo: todos os heróis e itens, com os textos em português do datafeed da Valve e a estrutura
 * (papéis, custo, receita) das constantes da OpenDota. Muda só com patch, então tudo fica em cache por um dia.
 * Se a Valve não responder, a grade sai com os nomes em inglês da OpenDota.
 */
public class GameGuideService {

    private static final Logger log = LoggerFactory.getLogger(GameGuideService.class);
    private static final String HERO_PREFIX = "npc_dota_hero_";
    private static final String RECIPE_PREFIX = "recipe_";
    private static final String HEROES = "heroes";
    private static final String ITEMS = "items";
    private static final int ULTIMATE = 1;
    private static final long PASSIVE = 1L << 1;
    private static final int[] TALENT_LEVELS = {10, 15, 20, 25};
    private static final Pattern BONUS_HEADING = Pattern.compile("^([+-]?)\\$([a-z_]+)$");
    private static final Pattern ENGLISH_LINE = Pattern.compile("(?m)^Em inglês:.*$");

    /** Rótulos dos bônus dos itens ({@code heading_loc} como "+$str"). */
    private static final Map<String, String> BONUS_LABELS = Map.ofEntries(
            Map.entry("str", "Força"),
            Map.entry("agi", "Agilidade"),
            Map.entry("int", "Inteligência"),
            Map.entry("all", "Todos os atributos"),
            Map.entry("selected_attrib", "Atributo principal"),
            Map.entry("primary_attribute", "Atributo principal"),
            Map.entry("damage", "Dano"),
            Map.entry("armor", "Armadura"),
            Map.entry("attack", "Velocidade de ataque"),
            Map.entry("hp", "Vida"),
            Map.entry("health", "Vida"),
            Map.entry("hp_regen", "Regeneração de vida"),
            Map.entry("mana", "Mana"),
            Map.entry("mana_regen", "Regeneração de mana"),
            Map.entry("move_speed", "Velocidade de movimento"),
            Map.entry("evasion", "Evasão"),
            Map.entry("spell_resist", "Resistência a magia"),
            Map.entry("magic_resist", "Resistência a magia"),
            Map.entry("lifesteal", "Roubo de vida"),
            Map.entry("spell_lifesteal", "Roubo de vida por feitiço"),
            Map.entry("spell_amp", "Amplificação de feitiços"),
            Map.entry("cast_range", "Alcance de lançamento"),
            Map.entry("attack_range", "Alcance de ataque"),
            Map.entry("status_resist", "Resistência a status"),
            Map.entry("cooldown_reduction", "Redução de recarga"),
            Map.entry("vision", "Visão"));

    private final OpenDotaClient openDota;
    private final ValveDatafeedClient valve;
    private final Cache<String, List<?>> lists;
    private final Cache<Integer, Optional<HeroDetail>> heroDetails;
    private final Cache<Integer, Optional<ItemDetail>> itemDetails;

    public GameGuideService(OpenDotaClient openDota, ValveDatafeedClient valve, Cache<String, List<?>> lists,
            Cache<Integer, Optional<HeroDetail>> heroDetails, Cache<Integer, Optional<ItemDetail>> itemDetails) {
        this.openDota = openDota;
        this.valve = valve;
        this.lists = lists;
        this.heroDetails = heroDetails;
        this.itemDetails = itemDetails;
    }

    /** Todos os heróis, em ordem alfabética do nome mostrado. */
    @SuppressWarnings("unchecked")
    public List<HeroCard> heroes() {
        return (List<HeroCard>) lists.get(HEROES, k -> loadHeroes());
    }

    /** Todos os itens que existem hoje (sem as receitas), em ordem de custo. */
    @SuppressWarnings("unchecked")
    public List<ItemCard> items() {
        return (List<ItemCard>) lists.get(ITEMS, k -> loadItems());
    }

    /** Página de um herói, ou vazio quando o id não existe. */
    public Optional<HeroDetail> hero(int heroId) {
        return heroDetails.get(heroId, this::loadHero);
    }

    /** Página de um item, ou vazio quando o id não existe. */
    public Optional<ItemDetail> item(int itemId) {
        return itemDetails.get(itemId, this::loadItem);
    }

    private List<HeroCard> loadHeroes() {
        Map<Integer, ValveHeroList.Hero> valveHeroes = new HashMap<>();
        try {
            valve.heroList().forEach(h -> valveHeroes.put(h.id(), h));
        } catch (ExternalServiceUnavailableException e) {
            log.warn("Lista de heróis da Valve indisponível, usando só a OpenDota: {}", e.getMessage());
        }
        return openDota.getHeroConstants().values().stream()
                .filter(h -> h.name() != null && h.localizedName() != null)
                .map(h -> card(h, valveHeroes.get(h.id())))
                .sorted(Comparator.comparing(HeroCard::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private static HeroCard card(OpenDotaHeroConstant h, ValveHeroList.Hero v) {
        String name = v != null && notBlank(v.nameLoc()) ? v.nameLoc() : h.localizedName();
        return new HeroCard(h.id(), stripPrefix(h.name(), HERO_PREFIX), name, h.primaryAttr(), h.attackType(),
                h.roles() == null ? List.of() : h.roles(), v == null ? null : v.complexity());
    }

    private List<ItemCard> loadItems() {
        Map<Integer, ValveItemList.Item> valveItems = new HashMap<>();
        try {
            valve.itemList().forEach(i -> valveItems.put(i.id(), i));
        } catch (ExternalServiceUnavailableException e) {
            log.warn("Lista de itens da Valve indisponível, usando só a OpenDota: {}", e.getMessage());
        }
        return openDota.getItemConstants().entrySet().stream()
                .filter(e -> e.getValue().displayName() != null && !e.getKey().startsWith(RECIPE_PREFIX))
                // Com a lista da Valve, só o que existe hoje no jogo; sem ela, só o que tem preço.
                .filter(e -> valveItems.isEmpty() ? cost(e.getValue()) > 0 : valveItems.containsKey(e.getValue().id()))
                .map(e -> itemCard(e.getKey(), e.getValue(), valveItems.get(e.getValue().id())))
                .sorted(Comparator.comparingInt(ItemCard::cost).thenComparing(ItemCard::name))
                .toList();
    }

    private static ItemCard itemCard(String key, OpenDotaItemConstant o, ValveItemList.Item v) {
        String name = v != null && notBlank(v.nameLoc()) ? v.nameLoc() : o.displayName();
        String english = v != null && notBlank(v.nameEnglishLoc()) ? v.nameEnglishLoc() : o.displayName();
        List<String> components = o.components() == null ? List.of()
                : o.components().stream().filter(Objects::nonNull).toList();
        return new ItemCard(o.id(), key, name, english, cost(o), o.quality(), components,
                v == null ? null : v.neutralTier());
    }

    private Optional<HeroDetail> loadHero(int heroId) {
        Optional<HeroCard> card = heroes().stream().filter(h -> h.id() == heroId).findFirst();
        if (card.isEmpty()) {
            return Optional.empty();
        }
        ValveHeroData.Hero h = valve.heroData(heroId);
        if (h == null) {
            return Optional.empty();
        }
        HeroCard hero = card.get();
        if (h.complexity() != null && hero.complexity() == null) {
            hero = new HeroCard(hero.id(), hero.key(), hero.name(), hero.primaryAttr(), hero.attackType(),
                    hero.roles(), h.complexity());
        }
        List<ValveAbility> abilities = h.abilities() == null ? List.of() : h.abilities();
        List<ValveAbility> talents = h.talents() == null ? List.of() : h.talents();
        HeroBaseStats stats = new HeroBaseStats(h.strBase(), h.strGain(), h.agiBase(), h.agiGain(), h.intBase(),
                h.intGain(), h.damageMin(), h.damageMax(), h.attackRate(), h.attackRange(), h.projectileSpeed(),
                h.armor(), h.magicResistance(), h.movementSpeed(), h.turnRate(), h.sightRangeDay(),
                h.sightRangeNight(), h.maxHealth(), h.healthRegen(), h.maxMana(), h.manaRegen());
        return Optional.of(new HeroDetail(hero, DatafeedText.clean(h.hypeLoc(), Map.of()),
                DatafeedText.clean(h.npeDescLoc(), Map.of()),
                h.roleLevels() == null ? List.of() : h.roleLevels(), stats,
                abilities.stream().filter(GameGuideService::visible).map(GameGuideService::ability).toList(),
                talents(talents, abilities)));
    }

    /** Skills que aparecem para o jogador: sem as escondidas e sem as que não têm nome. */
    private static boolean visible(ValveAbility a) {
        return notBlank(a.nameLoc()) && a.name() != null && !a.name().startsWith("generic_")
                && (behavior(a) & 1L) == 0;
    }

    private static HeroAbility ability(ValveAbility a) {
        Map<String, String> values = values(a);
        List<String> notes = a.notesLoc() == null ? List.of() : a.notesLoc().stream()
                .map(n -> DatafeedText.clean(n, values)).filter(GameGuideService::notBlank).toList();
        return new HeroAbility(a.id(), a.name(), DatafeedText.clean(a.nameLoc(), values),
                DatafeedText.clean(a.descLoc(), values), DatafeedText.clean(a.loreLoc(), values), notes,
                DatafeedText.clean(a.scepterLoc(), values), DatafeedText.clean(a.shardLoc(), values),
                a.type() == ULTIMATE, a.innate(), (behavior(a) & PASSIVE) != 0, damageType(a.damage()),
                piercesImmunity(a.immunity()), dispellable(a.dispellable()), a.maxLevel(),
                nonZero(a.cooldowns()), nonZero(a.manaCosts()), nonZero(a.healthCosts()), nonZero(a.castRanges()),
                selfDamage(a), a.hasScepter(), a.hasShard(), a.grantedByScepter(), a.grantedByShard(), table(a));
    }

    /** Linhas da tabela: só os valores com título, como o jogo mostra. */
    private static List<AbilityValue> table(ValveAbility a) {
        if (a.specialValues() == null) {
            return List.of();
        }
        return a.specialValues().stream()
                .filter(v -> notBlank(v.headingLoc()) && !v.headingLoc().startsWith("+$")
                        && !v.headingLoc().startsWith("-$") && v.values() != null && !v.values().isEmpty())
                .map(v -> new AbilityValue(v.name(), label(v.headingLoc()), v.values(), v.percentage(),
                        v.valuesScepter() == null ? List.of() : v.valuesScepter(),
                        v.valuesShard() == null ? List.of() : v.valuesShard()))
                .toList();
    }

    private static String label(String heading) {
        String text = DatafeedText.clean(heading, Map.of()).strip();
        if (text.endsWith(":")) {
            text = text.substring(0, text.length() - 1).strip();
        }
        if (text.equals(text.toUpperCase(java.util.Locale.ROOT)) && text.length() > 1) {
            text = text.charAt(0) + text.substring(1).toLowerCase(java.util.Locale.ROOT);
        }
        return text;
    }

    /**
     * Talentos aos pares por nível (10, 15, 20, 25). O texto usa {@code {s:valor}}, que vem do próprio talento ou, como
     * {@code {s:bonus_valor}}, do bônus que ele dá numa skill.
     */
    private static List<HeroTalent> talents(List<ValveAbility> talents, List<ValveAbility> abilities) {
        Map<String, Map<String, String>> fromAbilities = new HashMap<>();
        for (ValveAbility a : abilities) {
            if (a.specialValues() == null) {
                continue;
            }
            for (ValveAbility.SpecialValue v : a.specialValues()) {
                if (v.bonuses() == null) {
                    continue;
                }
                for (ValveAbility.Bonus b : v.bonuses()) {
                    // O texto do talento chama o valor de "bonus_" + nome do valor da skill, ex.: {s:bonus_damage}.
                    Map<String, String> values = fromAbilities.computeIfAbsent(b.name(), k -> new HashMap<>());
                    String value = DatafeedText.number(Math.abs(b.value()));
                    values.put(v.name(), value);
                    values.put("bonus_" + v.name(), value);
                }
            }
        }
        List<HeroTalent> out = new ArrayList<>();
        for (int i = 0; i < talents.size(); i++) {
            ValveAbility t = talents.get(i);
            Map<String, String> values = new HashMap<>(fromAbilities.getOrDefault(t.name(), Map.of()));
            values.putAll(values(t));
            String name = DatafeedText.clean(t.nameLoc(), values);
            if (notBlank(name)) {
                out.add(new HeroTalent(TALENT_LEVELS[Math.min(i / 2, TALENT_LEVELS.length - 1)], name));
            }
        }
        return out;
    }

    private Optional<ItemDetail> loadItem(int itemId) {
        List<ItemCard> all = items();
        Optional<ItemCard> card = all.stream().filter(i -> i.id() == itemId).findFirst();
        if (card.isEmpty()) {
            return Optional.empty();
        }
        ItemCard item = card.get();
        List<String> buildsInto = all.stream().filter(i -> i.components().contains(item.key()))
                .map(ItemCard::key).toList();
        ValveAbility a = valve.itemData(itemId);
        if (a == null) {
            return Optional.of(new ItemDetail(item, List.of(), List.of(), "", List.of(), null, null, List.of(),
                    buildsInto));
        }
        Map<String, String> values = values(a);
        List<ItemDetail.Section> sections = DatafeedText.sections(stripEnglish(a.descLoc()), values).stream()
                .map(s -> new ItemDetail.Section(s.title(), s.text())).toList();
        List<String> notes = a.notesLoc() == null ? List.of() : a.notesLoc().stream()
                .map(n -> DatafeedText.clean(n, values)).filter(GameGuideService::notBlank).toList();
        return Optional.of(new ItemDetail(item, bonuses(a), sections, DatafeedText.clean(a.loreLoc(), values), notes,
                first(a.cooldowns()), first(a.manaCosts()), table(a), buildsInto));
    }

    /** Bônus do item: os valores com título "+$atributo". */
    private static List<ItemDetail.Bonus> bonuses(ValveAbility a) {
        if (a.specialValues() == null) {
            return List.of();
        }
        List<ItemDetail.Bonus> out = new ArrayList<>();
        for (ValveAbility.SpecialValue v : a.specialValues()) {
            if (v.headingLoc() == null || v.values() == null || v.values().isEmpty()) {
                continue;
            }
            Matcher m = BONUS_HEADING.matcher(v.headingLoc().strip());
            if (!m.matches()) {
                continue;
            }
            String key = m.group(2);
            String sign = m.group(1).isEmpty() ? "+" : m.group(1);
            String value = sign + DatafeedText.levels(v.values()) + (v.percentage() ? "%" : "");
            out.add(new ItemDetail.Bonus(key, BONUS_LABELS.getOrDefault(key, key.replace('_', ' ')), value));
        }
        return out;
    }

    private static String stripEnglish(String desc) {
        return desc == null ? null : ENGLISH_LINE.matcher(desc).replaceAll("");
    }

    /** Valores usados no texto: cada {@code special_value} pelo nome, no formato "9 / 8 / 7". */
    private static Map<String, String> values(ValveAbility a) {
        Map<String, String> out = new LinkedHashMap<>();
        if (a.specialValues() != null) {
            for (ValveAbility.SpecialValue v : a.specialValues()) {
                if (v.name() != null && v.values() != null && !v.values().isEmpty()) {
                    out.put(v.name(), DatafeedText.levels(v.values()));
                    out.putIfAbsent(v.name().toLowerCase(java.util.Locale.ROOT), DatafeedText.levels(v.values()));
                }
            }
        }
        // Nomes que o texto usa e que a Valve manda fora de special_values.
        out.putIfAbsent("abilitycooldown", DatafeedText.levels(nonZero(a.cooldowns())));
        out.putIfAbsent("abilitymanacost", DatafeedText.levels(nonZero(a.manaCosts())));
        out.putIfAbsent("abilitycastrange", DatafeedText.levels(nonZero(a.castRanges())));
        return out.entrySet().stream().filter(e -> !e.getValue().isEmpty())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (x, y) -> x, LinkedHashMap::new));
    }

    /** Se a skill machuca o próprio herói: custa vida, ou tem um valor de dano ou custo em si mesmo. */
    private static boolean selfDamage(ValveAbility a) {
        if (!nonZero(a.healthCosts()).isEmpty()) {
            return true;
        }
        return a.specialValues() != null && a.specialValues().stream()
                .map(ValveAbility.SpecialValue::name).filter(Objects::nonNull)
                .map(n -> n.toLowerCase(java.util.Locale.ROOT))
                .anyMatch(n -> n.contains("health_cost") || n.contains("self_damage") || n.contains("hp_cost")
                        || n.contains("health_sacrifice") || n.contains("self_dmg"));
    }

    private static long behavior(ValveAbility a) {
        try {
            return a.behavior() == null ? 0 : Long.parseLong(a.behavior().strip());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String damageType(int damage) {
        return switch (damage) {
            case 1 -> "physical";
            case 2 -> "magical";
            case 4 -> "pure";
            default -> null;
        };
    }

    private static Boolean piercesImmunity(int immunity) {
        return switch (immunity) {
            case 1, 3 -> true;
            case 2, 4 -> false;
            default -> null;
        };
    }

    private static String dispellable(int dispellable) {
        return switch (dispellable) {
            case 1 -> "strong";
            case 2 -> "yes";
            case 3 -> "no";
            default -> null;
        };
    }

    /** A lista sem os zeros do fim; vazia quando é toda zero. */
    private static List<Double> nonZero(List<Double> values) {
        if (values == null || values.stream().allMatch(v -> v == null || v == 0)) {
            return List.of();
        }
        return values.stream().map(v -> v == null ? 0 : v).toList();
    }

    private static Double first(List<Double> values) {
        List<Double> v = nonZero(values);
        return v.isEmpty() ? null : v.get(0);
    }

    private static int cost(OpenDotaItemConstant o) {
        return o.cost() == null ? 0 : o.cost();
    }

    private static String stripPrefix(String name, String prefix) {
        return name.startsWith(prefix) ? name.substring(prefix.length()) : name;
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}
