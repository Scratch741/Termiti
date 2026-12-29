"""Úvod Thodosu: úpravy obrazů, které už olejem jsou (bouře, hospoda, druhý obraz Průzkumníka). Nové scény maluje tools/art_batches/uvod_thodos.json. Výstup: ~/Pictures/Generated/karty/uvod_thodos/<jméno>_v<n>.png
  python tools/uvod_thodos.py [jméno…]"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import scenky as K
from PIL import Image
R = 'app/src/main/res/drawable-nodpi/'; G = K.G + '/uvod_thodos'; os.makedirs(G, exist_ok=True)
Z = {  # jméno: (předloha, zadání, zachovat zbytek)
 'uvod_thodos_1': ('pribeh_vrak', 'Remove the small kneeling cloaked person and the violet glow on the sand; the beach is empty. The violet portal above the sea is much smaller, it is just closing, only a thin bright ring.', True),
 'sc_bash_1': ('sc_bash_1', 'In the left foreground behind the hooded figure stand four medieval villagers with burning torches at the edge of the clearing, seen from behind and from the side, they hold the torches high and light the way but keep a distance and lean back in fear.', True),
 'sc_u_gob_priest_2': ('sc_knez_1', 'All the villagers and the priest have turned their heads and stare straight at the hooded figure on the left. Their eyes glow bright green. The green light from the well is much stronger and lights their faces from below.', True),
 'sc_u_gob_guard_2': ('sc_domobrana_1', 'The soldier now holds the long parchment upside down and bends his head and neck far to the side, almost upside down, squinting at it in confusion. The two soldiers behind him lean over his shoulders and look at the parchment too.', True),
 # Tarkanova kouzelná hůl (dřív vypadala jako halapartna)
 'mezihra_tarkan_1': ('mezihra_tarkan_1', 'Replace the weapon with the crystal axe head in the hand of the tall mage by a magic wizard staff: a thick gnarled twisted wooden staff whose top splits into curling roots that hold one round glowing turquoise crystal orb. No blade, no axe head, no spear tip.', True),
 'mezihra_tarkan_2': ('mezihra_tarkan_2', 'Replace the weapon with the crystal axe head in the hand of the tall mage by a magic wizard staff: a thick gnarled twisted wooden staff whose top splits into curling roots that hold one round glowing turquoise crystal orb. No blade, no axe head, no spear tip.', True),
 'mezihra_bratr': ('mezihra_bratr', 'Replace the dark metal pole lying next to the sitting mage by a magic wizard staff: a thick gnarled twisted wooden staff whose top splits into curling roots that hold one round glowing turquoise crystal orb. No blade, no axe head, no spear tip. The staff leans on the steps beside him, its glowing orb is up.', True),
 'mezihra_portal': ('mezihra_portal', 'Replace the thin spear in the hands of the hooded wizard by a thick gnarled twisted wooden magic staff with curling roots at the top that hold a glowing violet crystal; the crystal touches the crack in the rock. No blade, no spear tip.', True),
 # opravy po kontrole příběhu
 'mezihra_prosba': ('mezihra_prosba', 'The horned man on the right has normal pale human skin instead of red skin, short dark hair, a friendly smile and long curved dark horns.', True),
 'sc_u_sin_nybras_2': ('sc_u_sin_nybras_2', 'Replace the bearded man in the robe on the left by a skinny stooped servant with a bare skull face in a worn long dark coat, one big iron key hanging on his neck, one finger raised.', True),
 'sc_kan_sabatha_1': ('sc_kan_sabatha_1', 'All liquid in all bottles, also the bottle in the hand of the woman and any bottle on the ground, is glowing toxic green instead of pink. Nothing is pink or violet.', True),
 'sc_u_kan_sabatha_2': ('sc_u_kan_sabatha_2', 'All liquid in all bottles, also the bottle in the hand of the woman and any bottle on the ground, is glowing toxic green instead of pink. Nothing is pink or violet. The eyes of the giant rat glow green.', True),
 'cela_dospely': ('mezihra_cela', 'Remove the small bed and the toy horse completely. On the floor in front of the wall is a large circle of burnt-out runes carved into the stone. In the circle lie heavy torn iron shackles with thick chains for a grown man and three broken wooden wizard staffs. Keep the tally marks on the wall, the open door and the torch.', True),
 # Sinister má zelené oči
 'pecet_peklo': ('pecet_nova', 'The face of the man is disfigured by many years in hell: ashen grey dead skin, deep black cracks with a faint dying ember glow running over the cheek, jaw and neck, one half of the face burnt and scarred like charred wood, sunken cheeks, dark hollow eye sockets, a few short broken black horn stumps on the forehead, thin patchy hair. His tired sad green eyes are still human. Keep the pose, the navy robe, the golden trim, the hood and the cracked green seal. No blood.', True),
 'synove_peklo': ('pribeh_synove', 'The face of the man lying on the ground is disfigured by many years in hell: ashen grey dead skin, deep black cracks with a faint dying ember glow running over the cheek, jaw and neck, one half of the face burnt and scarred like charred wood, sunken cheeks, dark hollow eye sockets, a few short broken black horn stumps on the forehead, thin patchy hair. His eyes are closed, he is peaceful. Remove the wooden toy horse completely, only the black cloak and snow are there. Keep the old king, the hooded mage and the gate exactly the same. No blood.', True),
 'pecet_boj': ('sinister_boj', 'The darkness under the hood is gone and his face is visible for the first time: an exhausted man of about forty disfigured by many years in hell, ashen grey dead skin, deep black cracks with a faint dying ember glow over the cheek and jaw, one half of the face burnt like charred wood, sunken cheeks, dark hollow eye sockets, two short broken black horn stumps on the forehead. The green glow in his eyes went out, he has tired sad human green eyes. His head sinks to the side, he is dying. The pink crystal in his hands is broken, cracked and dark without light. Keep the dark navy hooded robe, the massive golden collar, the steel gauntlets and the throne of black spikes exactly the same. No blood.', True),
 'zona_tvar': ('zona', 'The standing mage on the right in the black and teal robe has no beard and no visible face: inside his deep hood is only black darkness.', True),
 'pecet_roucho': ('mezihra_pecet', 'Replace the black plate armour completely by a heavy dark navy blue cloth robe with a broad ornate golden trim along the shoulders and a big navy hood with golden edge that has fallen back behind his head. No armour, no metal plates. The man looks older, about thirty-five, pale and exhausted with hollow cheeks and short stubble. The cracked green seal on his chest stays, broken into pieces.', True),
 'hospoda_zar': ('mezihra_hospoda_1', 'In the framed portrait on the wall, inside the pitch black hood of the painted lord, two narrow slanted slits of soft glowing green light shine out of the darkness instead of eyes. No pupils, no eyelids, no eyeballs, no face, only two green glowing slits with a soft green halo. The green light stays inside the hood and does not light the room.', True),
 'komnaty_oci': ('mezihra_komnaty', 'In the framed painting the smaller boy on the left has clearly visible bright green eyes. The scratched-out face of the taller boy stays the same.', True),
 'sc_kovar_1': ('sc_kovar_1', 'The smith holds two massive wide heavy iron shackles for a grown man with thick chain links, engraved with small faintly glowing blue runes, instead of the thin small rings.', True),
}
DAL = {
 'mezihra_vzpominka': ('mezihra_vzpominka', 'The small lone robed man at the end of the stone pier no longer holds a lantern: he holds up a round golden clock with a glowing violet dial and clearly visible clock hands, about as large as his chest.', True),
 'uvod_thodos_4b': ('uvod_thodos_4', 'The priest pulls both his hands back, they lie folded on his own side of the table next to the bowl and nothing glows on them. The arm in the black sleeve of the hooded figure on the left reaches forward and lies on the table with the open palm up; the small violet rune glows in this palm of the hooded figure. The priest stares at that palm and smiles.', True),
 'uvod_thodos_4': ('uvod_thodos_4', 'Remove the cross and the necklace from the chest of the priest, the robe is plain. The hood of the figure on the left hides the whole head, no hair and no beard is visible.', True),  # navazují na vybraný obraz: SRC=<cesta> python tools/uvod_thodos.py <jméno>
 'mezihra_hospoda_2': ('uvod_hospoda', 'The innkeeper is gone, a full steaming bowl of soup stands alone on the bar. The two eyes of the dark lord in the portrait now glow bright green and cast a faint green light on the hooded figure and the floor. Most candles have gone out, the room is darker.', True),
 'sc_u_gob_scout_2': ('sc_u_gob_scout_1', 'The goblin now lifts his booted leg high to the side, points at the big black boot with both hands and laughs with his mouth wide open. His other foot stays bare.', True)}
if __name__ == '__main__':
    for j in sys.argv[1:] or Z:
        src, p, drz = {**Z, **DAL}[j]
        t = os.path.join(G, 'src_' + src + '.png')
        if j in DAL: t = sys.modules['os'].environ['SRC']
        elif not os.path.exists(t): Image.open(R + src + '.webp').convert('RGB').save(t)
        for k in (1, 2, 3):
            d = f'{G}/{j}_v{k}.png'
            if not os.path.exists(d): K.uprav(t, p + (K.DRZ if drz else ''), d); print(j, k, flush=True)
    print('hotovo')
