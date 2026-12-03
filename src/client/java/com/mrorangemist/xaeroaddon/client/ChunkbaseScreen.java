package com.mrorangemist.xaeroaddon.client;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ChunkbaseScreen extends Screen {

	private static final int BUTTON_WIDTH = 150;
	private static final int BUTTON_HEIGHT = 18;

	private final Screen parent;
	private EditBox seedBox;

	public ChunkbaseScreen() {
		this(null);
	}

	public ChunkbaseScreen(Screen parent) {
		super(Component.literal("Chunkbase — предсказание структур"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		ChunkbaseState state = ChunkbaseState.get();
		seedBox = new EditBox(this.font, this.width / 2 - 100, 26, 200, 20, Component.literal("Seed"));
		seedBox.setMaxLength(20);
		seedBox.setHint(Component.literal("Сид мира"));
		seedBox.setValue(state.isActive() ? Long.toString(state.getSeed()) : "");
		addRenderableWidget(seedBox);
		addRenderableWidget(Button.builder(Component.literal("Применить сид"), b -> applySeed())
				.bounds(this.width / 2 - 100, 50, 98, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Выключить"), b -> ChunkbaseState.get().clear())
				.bounds(this.width / 2 + 2, 50, 98, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Все структуры: вкл"), b -> {
			ChunkbaseState.get().setAll(true);
			this.rebuildWidgets();
		}).bounds(this.width / 2 - BUTTON_WIDTH - 4, 74, BUTTON_WIDTH, 18).build());
		addRenderableWidget(Button.builder(Component.literal("Все структуры: выкл"), b -> {
			ChunkbaseState.get().setAll(false);
			this.rebuildWidgets();
		}).bounds(this.width / 2 + 4, 74, BUTTON_WIDTH, 18).build());
		List<Map.Entry<String, StructureSetMeta.Meta>> entries = new ArrayList<>(StructureSetMeta.allSets().entrySet());
		int perColumn = Math.max(4, (this.height - 135) / BUTTON_HEIGHT);
		for (int i = 0; i < entries.size(); i++) {
			String setId = entries.get(i).getKey();
			StructureSetMeta.Meta meta = entries.get(i).getValue();
			int column = i / perColumn;
			int row = i % perColumn;
			int x = this.width / 2 - BUTTON_WIDTH - 4 + column * (BUTTON_WIDTH + 8);
			int y = 98 + row * BUTTON_HEIGHT;
			if (y + BUTTON_HEIGHT > this.height - 52) {
				break;
			}
			boolean enabled = state.isEnabled(setId);
			String label = (enabled ? "✔ " : "✖ ") + meta.label();
			addRenderableWidget(Button.builder(Component.literal(label), b -> {
				boolean newValue = !ChunkbaseState.get().isEnabled(setId);
				ChunkbaseState.get().setEnabled(setId, newValue);
				b.setMessage(Component.literal((newValue ? "✔ " : "✖ ") + meta.label()));
			}).bounds(x, y, BUTTON_WIDTH, BUTTON_HEIGHT - 2).build());
		}
		addRenderableWidget(Button.builder(underlayLabel(), b -> {
			ChunkbaseState.get().setUnderlay(!ChunkbaseState.get().isUnderlay());
			b.setMessage(underlayLabel());
		}).bounds(this.width / 2 - 100, this.height - 48, 200, 18).build());
		addRenderableWidget(Button.builder(Component.literal("Готово"), b -> onClose())
				.bounds(this.width / 2 - 100, this.height - 26, 200, 20).build());
	}

	private static Component underlayLabel() {
		return Component.literal(ChunkbaseState.get().isUnderlay()
				? "Подложка биомов: вкл (только неисследованное)"
				: "Подложка биомов: выкл");
	}

	private void applySeed() {
		String text = seedBox.getValue().trim();
		if (text.isEmpty()) {
			return;
		}
		try {
			ChunkbaseState.get().setSeed(Long.parseLong(text));
		} catch (NumberFormatException ignored) {
		}
	}

	@Override
	public void onClose() {
		applySeed();
		if (parent != null && this.minecraft != null) {
			this.minecraft.setScreenAndShow(parent);
		} else {
			super.onClose();
		}
	}
}
