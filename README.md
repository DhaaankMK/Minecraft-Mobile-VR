<p align="center"><img src="icon.png" width="320" alt="Minecraft Mobile VR"></p>
<h1 align="center">Minecraft Mobile VR 1.0.0</h1>
<p align="center">Use o celular como óculos VR no Minecraft Java 1.21.1 (NeoForge).</p>

> [!IMPORTANT]
> **Instalar o mod NÃO é suficiente.** Você precisa do **Sunshine** no PC e do **Moonlight** no celular para ver o jogo no celular. O app **DhaaankMK-VR** é opcional e serve para o movimento da cabeça.
>
> **Abrir o menu VR:** digite `/vr` (ou `/mmvr`) no chat, ou aperte **F6**.

**[Site e guia](https://dhaaankmk.github.io/DhaaankMK-VR-Hub/#inicio)** · **[Download do .jar e do app (Releases)](https://github.com/DhaaankMK/Minecraft-Mobile-VR/releases)**

## O que você precisa

| Onde | O quê |
|---|---|
| PC | Minecraft Java 1.21.1, NeoForge, este mod e o Sunshine |
| Celular | Moonlight, óculos tipo Shinecon G10 e, se quiser, o app DhaaankMK-VR |
| Rede | PC e celular na mesma rede local (Wi-Fi 5 GHz recomendado) |

## Instalação

1. Coloque o `.jar` na pasta `mods` do NeoForge 1.21.1.
2. Instale o Sunshine no PC, abra `https://localhost:47990` e crie o usuário e a senha.
3. Instale o Moonlight no celular, adicione o PC e digite o PIN na página do Sunshine.
4. No Moonlight, abra **Desktop** e depois o Minecraft no PC, em tela cheia.
5. No jogo, digite `/vr` e escolha **Shinecon G10**.
6. **Opcional:** abra o DhaaankMK-VR no celular e conecte ao PC. Libere as portas UDP **4242** (cabeça) e **4243** (mãos) no firewall.
7. Olhe para a frente e aperte **F8**.

Sem o app, o mod funciona com a tela dividida e o controle pelo mouse.

## Teclas

| Tecla | Ação |
|---|---|
| F6 ou `/vr` | Menu VR |
| F7 | Mãos |
| F8 | Olhar para frente |
| F9 | Mouse / cabeça |
| F10 | Cabeça + mouse (reconecta) |

## Recursos

- Tela dividida com correção de lente: mundo, HUD, inventário e menus.
- Head tracking com proteção contra giro brusco.
- Cores vivas, nitidez e interface afastada.
- Texturas novas de chuva, neve, respingos e sol.

## Compilar

JDK 21: `./gradlew build` → `build/libs/`. O GitHub Actions também compila a cada envio e guarda o `.jar`.

## Avisos

Partes do código e dos textos foram feitas com assistência de IA (Claude). Projeto de fã de **DhaaankMK**. NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.
