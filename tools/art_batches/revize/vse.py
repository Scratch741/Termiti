"""Revize 2026-12-29: scény sjednocené podle portrétů. Spuštění vypíše JSON zadání pro tools/obraz_ref.py."""
import json
KEEP=' Keep the place, camera angle, composition, all other characters and objects and the light of image 1 unchanged.'
HRAC=' The hooded traveller seen from behind wears a plain clean pure black hooded cloak, intact, no torn edges.'
FULL=' The picture fills the whole frame down to the bottom edge: paint a natural detailed floor in the foreground instead of the empty flat dark strip.'
Z={}
def o(key,vzor,popis,src=None,n=2,ocas=KEEP): Z[key]={"ref":[src or key]+([vzor] if vzor else []),"p":"Edit image 1. "+popis+ocas,"n":n}
IS=' is now exactly the character from image 2: '
# --- Temný les
imp='The small imp'+IS+'the same ragged grey-brown hood with two big curved horns, black smoky body, burning orange eyes and jagged glowing grin, ember claws.'
o('sc_imp_1','les_imp',imp+' On the left burnt trees, on the right green trees with small price tags on strings.'+FULL+' Mossy forest ground with roots, ash and fallen leaves.')
o('sc_u_swp_imp_2','les_imp',imp+HRAC+FULL+' Mossy forest ground with roots, ash and fallen leaves.')
nek='The necromancer'+IS+'the same skull face deep inside the same ragged black-green hood, no hair at all, the same tattered dark robe, bony hands with green ghostly smoke.'
for i in(1,2,3): o(f'sc_nekromancer_{i}','les_nekromancer',nek+[' He raises both arms over the open grave.',' He raises both arms over the open grave, a natural pale skeleton hand reaches out of the grave in soft green mist.',' He kneels sadly and pushes the soil back over the grave with both bony hands.'][i-1])
o('sc_damien_2','les_damien','The demon Damien'+IS+'the same black hood with two thick antlers, burnt skull face with red glowing eyes, black spiked thorny armor with glowing cracks. He is large, close to the viewer, same size and place as in image 3, and he looks down in shock at the bright green fresh grass and small flowers sprouting around his boots. On the left the burning red forest, on the right the green forest.',src='sc_damien_1',ocas=' Keep the forest, the big tree and the light of image 1.')
Z['sc_damien_2']['p']=Z['sc_damien_2']['p'].replace(', same size and place as in image 3','')
kuk='The witch Kukudrap'+IS+'the same broad wrinkled greenish face, one bulging eye, big wide nose, long black stringy hair, black robe and necklace of small skulls.'
o('sc_kukudrap_1','bazina_jezibaba',kuk+' She stirs the cauldron with a big wooden spoon and looks at the viewer.')
o('sc_u_swp_kukudrap_2','bazina_jezibaba',kuk+' She points with her finger at the closed door with two hats hanging on it.')
hr='the man from image 2: the same stern young face, the same olive-brown hood and belted coat, the same curved dagger in his hand'
o('sc_hrdlorez_1','gehenna_hrdlorez','Show the brick vault brighter and closer: hooks and chains hang from the ceiling, one empty rope noose in the middle, a burning lantern from image 2 stands on the wooden table and a curved dagger lies next to it. Nobody is there. Warm yellow lantern light on the bricks.',ocas='')
o('sc_hrdlorez_2','gehenna_hrdlorez','Now '+hr+' stands in the brick vault under the hooks and chains, holding the burning lantern up in the other hand, one empty rope noose hangs beside him. He stares at the viewer. Warm yellow lantern light, his figure is big and clearly visible.',src='sc_hrdlorez_1',ocas=' No scythe, no skull.')
# --- Mrazivá pustina
o('sc_u_mra_duo_2','mraz_dvojice','The two skeleton brothers are exactly the two characters from image 2: the left one has a pitch black skull and dark red plate armor, the right one has a pale bone skull and torn brown leather armor. The skull of the left one must be black.'+HRAC)
o('sc_u_mra_lich_2','mraz_lich','The lich'+IS+'the same bare bone skull burning with blue flames, no human face, no skin, the same dark red armor with white plates. The water from his watering can freezes into ice on the pot.')
o('sc_u_mra_occultist_2','mraz_okultistka','The woman in front of the ice pillars'+IS+'the same pale face with blue lips and frost on the cheek, the same black hood covering her hair, the same black robe, an ice dagger in her hand. Her other hand is raised and frost spreads from it.'+HRAC)
o('sc_mra_okultistka_1','mraz_okultistka','The woman in front of the ice pillars'+IS+'the same pale face with blue lips, the same black hood covering her hair, the same black robe. She points at an empty ice pedestal.'+HRAC)
o('sc_u_mra_demon_3','mraz_demon','The frost demon'+IS+'the same greenish gaunt face with two short curved horns, long pale stringy hair, torn dark blue coat with a silver collar, red sash. He thrusts his frosty axe at the viewer and a burst of ice shards flies from it.')
hor='A dwarf miner with a braided orange beard and an old dented iron helmet with one candle on it sits on a wooden powder crate in a mine and eats a chunk of dark bread with bacon from a cloth. '
o('sc_hornik_1',None,hor+'Next to him wooden powder kegs with ropes, a pickaxe leaning on a beam, a dark mine tunnel with rails goes down on the left. No modern dynamite sticks, no sandwich. Realistic grim painterly face, not cartoonish.',ocas=' Keep the pose and the warm candle light of image 1.')
o('sc_hornik_2',None,hor+'He stopped eating and points with his pickaxe into the dark mine tunnel on the left; deep in the tunnel two small red glowing eyes of a black stone figure shine. Next to him wooden powder kegs with ropes. No modern dynamite sticks, no sandwich, no sparks. Realistic grim painterly face, not cartoonish.',src='sc_hornik_1',ocas=' Keep the warm candle light of image 1.')
# --- Dominor
ork='The orc chief'+IS+'the same green face with big lower tusks, long black hair and short black beard, brown leather armor with metal shoulder plates, a heavy axe leaning beside him.'
o('sc_vudce_orku_1','dominor_vudce_orku',ork+' He sits behind a straight sturdy wooden table in the gold mine, bites a gold nugget and raises a wooden beer mug, lantern on the table, heaps of gold nuggets and gold bars around.'+FULL,ocas=' Keep the wooden mine beams and the warm lantern light of image 1.')
o('sc_vudce_orku_2','dominor_vudce_orku',ork+' He jumps up from behind the table and slams both fists on it, the wooden beer mug falls over and beer spills, he roars angrily at the viewer, heaps of gold around.'+FULL,src='sc_vudce_orku_2',ocas=' Keep the wooden mine beams and the warm lantern light of image 1.')
o('sc_lycosa_1',None,'The traveller seen from behind now has the big black hood pulled over the head, no hair visible.'+HRAC)
o('mezihra_erwin',None,'The old king holds a small oval portrait of a young fair-haired queen in a golden frame in both hands and looks at it sadly. There is no wooden toy, no horse anywhere.')
# --- Draunn
tai='The figure'+IS+'the same half golden half grey cracked skull with one violet glowing eye, the same torn dark blue hood with silver pattern, silver armor, holding the round stone with violet glow from image 2 in his bony hand.'
o('sc_u_dra_tainted_1','draunn_zkazeny',tai+' He stands next to the broken round stone seal and is a bit larger and well lit.')
o('sc_u_dra_tainted_2','draunn_zkazeny',tai+' He stretches his other bony hand to the viewer, he is a bit larger and well lit.')
hel='The demon on the throne'+IS+'the same dark purple-black skin, short horns, pointed ears, stone plates with carved runes fixed on his forehead and cheek.'
o('sc_hellscream_1','draunn_hellscream',hel+' He roars with a wide open mouth full of teeth, stones fly around.'+HRAC)
o('sc_u_dra_hellscream_2','draunn_hellscream',hel+' His mouth is closed, he holds his hand behind his ear and listens, dust falls from the ceiling.'+HRAC)
o('sc_pecet_1',None,'The broken round stone seal has a clearly visible imprint of a human hand melted deep into the stone, dark and burnt with small orange embers on its edges, no violet light, no glowing. The hooded traveller stands in front of it and holds the own open palm next to the imprint, comparing it; the palm has only a tiny faint violet mark.'+HRAC)
# --- Exatram
o('sc_u_exa_banshee_1','exatram_banshee','The floating banshee'+IS+'the same dead pale face, ragged grey hood over long white hair, torn dark red dress.')
o('sc_u_exa_banshee_2','exatram_banshee','The floating banshee'+IS+'the same dead pale face, ragged grey hood over long white hair, torn dark red dress. She screams.')
o('sc_u_exa_azazel_2','sopka_azazel','The skeleton archer in the window'+IS+'the same red helmet with plume. He has just released the bowstring; one single burning arrow with the steel tip in front flies from the window to the right side of the picture, feathers at its back end, a trail of fire behind it.')
# --- Drakhar
uc='the same rust-red hooded robe with a round metal clasp as in image 2'
o('sc_ucen_1','drakhar_ucen','The young man wears '+uc+', clean and whole. He is a pale young student with a human face.')
o('sc_ucen_2','drakhar_ucen','The young man wears '+uc+', now torn and singed. His face is grey, hollow and half dead.')
o('sc_ucen_3','drakhar_ucen','The skeleton'+IS+'the same skull under the same torn rust-red hood, the same torn rust-red robe with a round metal clasp covering his whole body, bony hands. He holds the parchment.')
sp='The ghost teacher'+IS+'the same glowing green skull deep inside the same dark blue-black hood, dark ragged robe with green glowing edges, green glowing bony claws. '
o('sc_spektral_1','drakhar_spektral',sp+'He points at the pupils.'); o('sc_spektral_2','drakhar_spektral',sp+'He points at the pupils.'); o('sc_spektral_3','drakhar_spektral',sp+'He covers his skull with one claw in despair.')
sm='The skeleton in the doorway'+IS+'the same skull under the same black hood, black robe with a red-brown belt, black plate shoulder and arm armor, a lit candle in one hand and the big battle axe on his shoulder.'
o('sc_smrtonos_1','drakhar_smrtonos',sm+' White ghosts sit in a row in the waiting room.'+HRAC+FULL+' Old wooden floorboards.')
o('sc_u_cit_deathbringer_2','drakhar_smrtonos',sm+' He points with his bony finger at the traveller, the white ghosts in the row point too.'+HRAC+FULL+' Old wooden floorboards.')
st='The knight'+IS+'the same black closed helmet with a black plume, the same dark steel plate armor, the same tall halberd, the same black shield shaped like a castle tower with battlements and a skull on it.'
o('sc_strazce_1','citadela_strazce',st+FULL+' Old stone paving.'); o('sc_strazce_2','citadela_strazce',st+FULL+' Old stone paving with red light.')
o('sc_efrit_1',None,'One last sheet of paper falls in the light of the burnt library.'+FULL+' Ash, burnt books and paper on the stone floor.')
pr='The leader in the middle of the row'+IS+'the same screaming skull in the same orange-red open roman style helmet with a crest, the same orange-red cape. The other skeletons keep their simple grey hoods.'
o('sc_prizrak_1','drakhar_prizrak',pr+HRAC); o('sc_u_cit_phantom_2','drakhar_prizrak',pr+' He points with his sword at the traveller.'+HRAC)
o('mezihra_ohen',None,HRAC+' The cloak covers the whole body, no armor. The horned man with the apple stays exactly the same.')
# --- Komnaty
o('sc_u_kom_silvos_2','komnaty_silvos','The zombie coming out of the dark cage'+IS+'the same huge fat bald stitched body, sewn pale face, iron collar, tight dark red stitched shirt, big hands. The grey cat runs away.'+HRAC)
o('sc_u_kom_yavimaya_2','komnaty_yavimaya','The skeleton knight'+IS+'the same bare skull, the same bright blue plate armor with gold trim, the same long blue sword. He stands in the same heroic attacking pose over the overturned school desk.')
vi='The creature behind the open grate'+IS+'the same spider with black hairy legs with red joints, green-black head with red eyes, a big body made of sewn pieces of green snake skin and one snake tail curled up.'
o('sc_viper_1','komnaty_viper',vi+HRAC); o('sc_u_kom_viper_2','komnaty_viper',vi+' It hisses and leans out of the cage.'+HRAC)
o('sc_u_kom_orochi_2','komnaty_orochi','The three-headed skeleton'+IS+'three skulls on one ribcage held together by copper straps, a chain around the shoulder, green mist inside. He stands with crossed arms and the side heads look away from each other.')
# --- Gehenna
lu='The golden king'+IS+'the same golden metallic skull and golden crown, black cloth around the neck, golden armor. '
o('sc_lucifer_1','sopka_lucifer',lu+'He admires himself in the polished golden shield.'); o('sc_lucifer_2','sopka_lucifer',lu+'The gold of his shoulder melts and splashes away, his jaw drops in horror.')
ab='The skeleton general'+IS+'the same skull in the same red riveted helmet with a spike, dark red armor, red cape, long sword on his back. '
o('sc_abaddon_1','sopka_abaddon',ab+'He stands on the burnt battlefield and looks into the distance.'); o('sc_abaddon_2','sopka_abaddon',ab+'He bends down and looks at one small green blade of grass growing from the ash.')
la='The big demon craftsman seen from behind'+IS+'the same dark red hooded cloak, no horns, no tail, four muscular arms with black bracers. '
for i in(1,2): o(f'sc_laciel_{i}','sopka_laciel',la+'He works at the bench on clay demon figures.'+(' A small finished demon with a pickaxe on his shoulder walks away through the open door.' if i==2 else '')+FULL)
o('mezihra_brana','mezihra_ohen',HRAC+' He jumps into the lava pit towards the glowing gate. The horned man on the edge who waves is exactly the horned man from image 2: the same young handsome smiling face, curved black horns, black coat with gold buttons and high collar.')
# --- Za branou
o('sc_plaguemaster_1','gehenna_plaguemaster','The master of plague'+IS+'the same yellow skull, purple hood, heavy purple plate armor with golden spikes and the rusty axe. He kneels on one knee and reaches out his hand to his rats, sad.'+FULL)
ho='The empty golden armor'+IS
o('sc_hollow_1','gehenna_hollow',ho+'the same golden plate armor and closed golden helmet with a pointed top. He holds his fist on his chest.'+FULL)
o('sc_hollow_2','gehenna_hollow',ho+'the same golden plate armor and golden helmet, but the visor is open and there is only black emptiness inside.'+FULL)
co='The doll maker'+IS+'the same purple stitched hood and robe, the same grey sewn face with a stitched mouth. '
o('sc_corpsemaker_1','gehenna_corpsemaker',co+'He stands in the light in the middle, clearly visible, and threads a big needle. Rag dolls sit on both sides.'+FULL)
o('sc_u_geh_corpsemaker_2','gehenna_corpsemaker',co+'He stands in the light in the middle, clearly visible, holds a big needle and a new small rag doll in a black hooded cloak. Rag dolls sit on both sides.'+FULL)
o('mezihra_hlas',None,HRAC)
# --- Kerning
ne='The monster'+IS+'the same body built of sharp grey stones and golden crystals, stone face with jagged teeth and small orange eyes. '
o('sc_kan_netvor_1','dul_netvor',ne+'It lies in bed under a grey blanket in the broken cave and grumbles, a candle beside it.'+HRAC+FULL)
o('sc_u_kan_monster_2','dul_netvor',ne+'It lies in bed under a grey blanket, its eyes glow angrily and it lifts its stone fist.'+HRAC+FULL)
le='The giant fish'+IS+'the same brown golden scaly skin, yellow eyes and long sharp teeth. '
o('sc_kan_leviatan_1','kanaly_leviatan',le+'It looks out of the round sewer pipe at the traveller.'+HRAC); o('sc_u_kan_leviathan_2','kanaly_leviatan',le+'It is stuck in the round sewer pipe and rolls its eyes at the traveller.'+HRAC)
ro='The skeleton'+IS+'the same skull under the same ragged dark hood, the same rotten torn robe over his ribs, big bony claws. '
o('sc_u_kan_rotter_1','kanaly_hnilak',ro+'He scrapes the mortar out of the brick wall with a small trowel.'); o('sc_u_kan_rotter_2','kanaly_hnilak',ro+'He breaks through the brick wall, bricks fly around.')
Z['kanaly_sabatha']={"ref":["kanaly_sabatha"],"p":"Edit image 1. All the potions in the glass bottles are now glowing green instead of pink, with soft green light on the glass. Everything else stays exactly the same: the witch with the big black hat, her pose, face, clothes, shelves and the background.","w":1024,"h":1024,"n":2}
asx='The undead king'+IS+'the same skull with the same tall dark iron crown with long spikes, green corroded armor with an open ribcage, torn black cape, the long dark sword. '
o('sc_kan_astaroth_1','kanaly_astaroth',asx+'He stands on the stone platform and raises both arms to the audience.'+HRAC); o('sc_kan_astaroth_2','kanaly_astaroth',asx+'He sits on the stone step, tired, and pets the rats at his feet.'+HRAC)
o('sc_shadowsoul_1',None,'The shadow figure and the wall of masks stay the same.'+FULL+' Old stone floor.'); o('sc_shadowsoul_2',None,'The shadow figure with the mask and the wall of masks stay the same.'+FULL+' Old stone floor.')
ka='The horned woman'+IS+'the same face, long red hair, curled ram horns, dark leather corset armor with red trousers and black boots, the same sword, the same black horse with burning mane. '
o('sc_kasadya_1','gehenna_kasadya',ka+'The horse rears up.'+HRAC); o('sc_u_kan_kasadya_2','gehenna_kasadya',ka+'She rides out of the water with a drawn sword.'+HRAC)
kb='The horned woman'+IS+'the same face, long red hair, curled ram horns, dark leather corset armor with red trousers and black boots. '
o('sc_kasadya_2','gehenna_kasadya',kb+'She kneels in the circle of four hooded mages. There is no horse.'); o('kasadya_promenena','gehenna_kasadya',kb+'She stands with two swords and the four colors of magic swirl around her. There is no horse.')
# --- Síň smrti
si='The panther demon'+IS+'the same muscular black body with glowing violet-pink cracks, leopard head with violet flames above it and small horns. '
o('sc_sin_sitri_1','sin_sitri',si+'He walks out of the gate, the wings are folded.'+HRAC); o('sc_u_sin_sitri_2','sin_sitri',si+'He roars and spreads huge dark wings.'+HRAC)
o('mezihra_zrada','mezihra_ohen','The horned man is exactly the horned man from image 2: the same young handsome face, curved black horns, black coat with gold buttons and high collar. He holds the violet flame on his palm and smiles coldly.'+HRAC+' The cloak covers the whole body.')
o('mezihra_zrada_2','rahovarth_kral','The skeleton king'+IS+'the same skull, golden crown with red gems, black and gold armor with a big red gem, violet cloth. He holds the violet flame on his palm.'+HRAC+' The cloak covers the whole body.')
o('sc_rahovarth_1','rahovarth_kral','The skeleton king'+IS+'the same skull, golden crown with red gems, black and gold armor with red gems, violet cloth. Violet light shines from cracks in his bones and armor.')
o('sc_rahovarth_2','mezihra_ohen','The man is exactly the man from image 2 but without the horns: the same young handsome face and dark hair, the same black coat with gold buttons and high collar. Two broken horn stumps are on his forehead. He looks down at his own empty hands.')
print(len(Z)); json.dump(Z,open('tools/art_batches/revize/vse.json','w',encoding='utf8'),ensure_ascii=False,indent=1)
