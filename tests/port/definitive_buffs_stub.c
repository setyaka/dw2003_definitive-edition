/* What definitive.c calls outside the units tests/port/definitive_buffs.py links: the gym and map-banner save-state
 * hooks, STFGTREP's knocked-out flag, and unused checkpoint field/dialog hooks. */
#include "definitive.h"
#include "fieldstg.h"
#include "heap.h"
#include "message.h"

FieldstgStageState fieldstg_stage;
HeapObjects heap_objects;

int dw3_travel_node(s32 map, s32 *x, s32 *y, s32 *dir) {
    (void)map;
    (void)x;
    (void)y;
    (void)dir;
    return 0;
}

Object *fieldstg_dialog_create_raw_player(u8 *messages) {
    (void)messages;
    return NULL;
}

Object *message_box_create(s32 arg0, u8 *text, s32 arg2) {
    (void)arg0;
    (void)text;
    (void)arg2;
    return NULL;
}

void def_gym_savestate(struct PortState *s) {
    (void)s;
}

void def_map_banner_savestate(struct PortState *s) {
    (void)s;
}

void port_party_xp_knocked_out(int slot, int knocked_out) {
    (void)slot;
    (void)knocked_out;
}
