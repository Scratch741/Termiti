"""Úpravy vybraných velkých scén kampaně (Qwen): python tools/kampan_upravy.py → ~/Pictures/Generated/karty/<scéna>/uprava_<n>.png"""
import os, sys; sys.path.insert(0, os.path.dirname(__file__)); import scenky as sc
G = sc.G; K = ' Keep the painting style, brushwork, composition and everything else unchanged. No text.'
U = [('mezihra_portal', 'mezihra_portal', 3, 'Remove the sailing ship inside the violet portal. The portal is an empty bright swirling violet vortex above the sea; nothing sails there. Keep the hooded figure at the ship\'s wheel in the foreground.' + K),
     ('mezihra_zrada', 'mezihra_ohen', 3, 'Keep the horned man in exactly the same sitting forward pose offering his open hand to the hooded figure seen from behind, but change the place and mood: they are now in the open gate of hell with dark crimson stone walls, there is no campfire, no basket and no fruit. In his open palm burns a violet flame of power, his eyes glow violet, thin cracks of violet light run over his face and neck, his smile is now cold and triumphant. Violet light replaces the firelight. Same painting style, no text.')]
if __name__ == '__main__':
    for cil, src, v, p in U:
        os.makedirs(f'{G}/{cil}', exist_ok=True)
        for n in range(1, 5):
            d = f'{G}/{cil}/uprava_{n}.png'
            if not os.path.exists(d): print(cil, n, flush=True); sc.uprav(f'{G}/{src}/{src}_kampan_sceny_v{v}.png', p, d)
    print('hotovo úpravy')
