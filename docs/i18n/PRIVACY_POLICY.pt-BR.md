# Política de Privacidade — SolarArc

**Data de vigência:** 2 de dezembro de 2026 · **Pacote:** `io.appfactory.solararc` · **Contato:** support@appfactory.io

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | **Português (Brasil)** | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

---

## Visão Geral
O SolarArc foi projetado com arquitetura rigorosa de **privacidade em primeiro lugar e funcionamento offline**. Seus locais de fotografia, planos de ensaio e horários astronômicos pertencem exclusivamente a você.

## 1. Edição FOSS (F-Droid / IzzyOnDroid / GitHub Releases)
- **Zero acesso à Internet:** A compilação FOSS declara **zero permissão `INTERNET`** no manifesto Android.
- **Processamento 100% no dispositivo:** Todos os cálculos solares e lunares (Jean Meeus e NOAA 1900–2100), direções de bússola, fórmulas de sombra e banco de cidades rodam inteiramente no aparelho.
- **Zero coleta de dados:** Zero telemetria, zero análise e zero rastreadores.

## 2. Edição Google Play
- **Funcionamento offline completo:** Todas as calculadoras astronômicas e bancos de dados funcionam totalmente offline sem exigir conta.
- **Sincronização em nuvem opcional:** O login via Google ou E-mail/Senha é opcional para backup criptografado de locais, planos e alertas via Firebase Auth e Firestore isolados. Nunca vendemos ou compartilhamos seus dados.
- **Controle e exclusão de conta:** Exporte dados para CSV/JSON a qualquer momento ou exclua permanentemente sua conta e dados na nuvem em **Ajustes -> Conta -> Excluir conta**.

## 3. Permissões Explicadas
- **`ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` (Opcional):** Usada exclusivamente no dispositivo para calcular azimute e altitude locais.
- **`CAMERA` (Opcional, Pro):** Usada exclusivamente para a sobreposição AR ao vivo com CameraX sem gravar ou enviar imagens.
- **`POST_NOTIFICATIONS` (Opcional):** Usada pelo WorkManager para entregar lembretes locais de hora dourada, hora azul e nascer da lua.

## 4. Contato
Para dúvidas sobre privacidade, abra uma issue no [GitHub](https://github.com/maansinghsidhu/solar-arc/issues) ou contate support@appfactory.io.
