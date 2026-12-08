#include <stdio.h>
#include "definitive.h"
#include "gamestate.h"

static int failures = 0;

static void check(const char *label, int got, int want) {
    if (got != want) {
        printf("FAIL %s: got %d, want %d\n", label, got, want);
        failures++;
    } else {
        printf("ok   %s: %d\n", label, got);
    }
}

int main(void) {
    GamestateStats current = { 0 };
    GamestateStats before = { 0 };
    int money = 99;

    check("DEF_TRAIN_NO_STAT_LOSS enabled by default", def_train_no_stat_loss_on(), EXPECTED_ON);
    current.values[1] = 2;
    current.stats[0] = 30;
    before.values[1] = 10;
    before.stats[0] = 60;
    check("forget with insufficient gold refused", def_train_forget(&current, &before, &money), 0);
    check("insufficient gold unchanged", money, 99);
    check("stats unchanged when forget is refused", current.stats[0], 30);
    check("TP unchanged when forget is refused", current.values[1], 2);

    money = 150;
    check("forget with 100G succeeds", def_train_forget(&current, &before, &money), 1);
    check("forget charges exactly 100G", money, 50);
    check("forget restores stats", current.stats[0], 60);
    check("forget restores TP", current.values[1], 10);
    return failures ? 1 : 0;
}
