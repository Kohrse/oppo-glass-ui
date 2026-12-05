# feature/keyboard  (Glass Keyboard, planned)
Will follow the same layers as feature/island:
domain/ (layouts, key models) · data/ · service/ (GlassImeService : InputMethodService) · ui/ (Compose keys)
Reuses core/glass (GlassSurface), core/settings and core/common/ComposeHostOwner.
Privacy: no INTERNET permission, no text persistence, no analytics.
