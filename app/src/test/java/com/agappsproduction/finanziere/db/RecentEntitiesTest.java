package com.agappsproduction.finanziere.db;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import com.agappsproduction.finanziere.model.Account;
import com.agappsproduction.finanziere.model.Payee;
import com.agappsproduction.finanziere.model.Project;
import com.agappsproduction.finanziere.test.AccountBuilder;
import com.agappsproduction.finanziere.test.TransactionBuilder;

import static org.junit.Assert.assertEquals;

public class RecentEntitiesTest extends AbstractDbTest {

    private Account account;

    @Override
    public void setUp() throws Exception {
        super.setUp();
        account = AccountBuilder.createDefault(db);
    }

    @Test
    public void should_return_at_most_10_payees_used_last_newest_first() {
        for (int i = 1; i <= 12; i++) {
            payment("P" + i);
        }
        assertEquals(
                titles("P12", "P11", "P10", "P9", "P8", "P7", "P6", "P5", "P4", "P3"),
                titlesOf(db.getRecentlyUsedEntities(Payee.class, "payee_id")));
    }

    @Test
    public void should_move_a_payee_to_the_top_when_it_is_used_again() {
        payment("A");
        payment("B");
        payment("C");
        payment("A");
        assertEquals(titles("A", "C", "B"), titlesOf(db.getRecentlyUsedEntities(Payee.class, "payee_id")));
    }

    @Test
    public void should_skip_inactive_payees_and_still_fill_the_list() {
        for (int i = 1; i <= 12; i++) {
            payment("P" + i);
        }
        Payee p12 = db.findEntityByTitle(Payee.class, "P12");
        p12.isActive = false;
        db.saveOrUpdate(p12);
        List<Payee> recent = db.getRecentlyUsedEntities(Payee.class, "payee_id");
        assertEquals(10, recent.size());
        assertEquals("P11", recent.get(0).title);
        assertEquals("P2", recent.get(9).title);
    }

    @Test
    public void should_ignore_transactions_without_the_entity_and_templates() {
        TransactionBuilder.withDb(db).account(account).amount(-100).create();
        TransactionBuilder.withDb(db).account(account).amount(-100).payee("T").makeTemplate().create();
        assertEquals(0, db.getRecentlyUsedEntities(Payee.class, "payee_id").size());
    }

    @Test
    public void should_find_recent_projects() {
        TransactionBuilder.withDb(db).account(account).amount(-100).project("Home").create();
        TransactionBuilder.withDb(db).account(account).amount(-100).project("Trip").create();
        assertEquals(titles("Trip", "Home"), titlesOf(db.getRecentlyUsedEntities(Project.class, "project_id")));
    }

    @Test(expected = IllegalArgumentException.class)
    public void should_not_accept_an_unknown_column() {
        db.getRecentlyUsedIds("title; drop table transactions", 10);
    }

    @Test
    public void should_list_only_the_categories_used_with_the_payee_newest_first() {
        com.agappsproduction.finanziere.model.Category food = category("Food");
        com.agappsproduction.finanziere.model.Category fuel = category("Fuel");
        com.agappsproduction.finanziere.model.Category gifts = category("Gifts");
        paymentIn("Shop", food);
        paymentIn("Shop", fuel);
        paymentIn("Other", gifts);
        paymentIn("Shop", food);
        long shop = db.findEntityByTitle(Payee.class, "Shop").id;
        assertEquals(java.util.Arrays.asList(food.id, fuel.id), db.getRecentCategoryIdsForPayee(shop, 10));
    }

    @Test
    public void should_limit_the_payee_categories_and_ignore_none_and_templates() {
        List<Long> expected = new ArrayList<>();
        for (int i = 1; i <= 12; i++) {
            com.agappsproduction.finanziere.model.Category c = category("C" + i);
            paymentIn("Shop", c);
            expected.add(0, c.id);
        }
        TransactionBuilder.withDb(db).account(account).amount(-100).payee("Shop").create(); // no category
        TransactionBuilder.withDb(db).account(account).amount(-100).payee("Shop").category(category("T")).makeTemplate().create();
        long shop = db.findEntityByTitle(Payee.class, "Shop").id;
        assertEquals(expected.subList(0, 9), db.getRecentCategoryIdsForPayee(shop, 9));
        assertEquals(expected, db.getRecentCategoryIdsForPayee(shop, 20));
    }

    @Test
    public void should_return_nothing_for_no_payee_or_a_payee_without_history() {
        paymentIn("Shop", category("Food"));
        payment("New");
        assertEquals(0, db.getRecentCategoryIdsForPayee(0, 10).size());
        assertEquals(0, db.getRecentCategoryIdsForPayee(db.findEntityByTitle(Payee.class, "New").id, 10).size());
        assertEquals(0, db.getRecentCategoryIdsForPayee(987654, 10).size());
    }

    private com.agappsproduction.finanziere.model.Category category(String name) {
        return new com.agappsproduction.finanziere.test.CategoryBuilder(db).withTitle(name).create();
    }

    private void paymentIn(String payee, com.agappsproduction.finanziere.model.Category category) {
        TransactionBuilder.withDb(db).account(account).amount(-100).payee(payee).category(category).create();
    }

    private void payment(String payee) {
        TransactionBuilder.withDb(db).account(account).amount(-100).payee(payee).create();
    }

    private static List<String> titles(String... titles) {
        List<String> list = new ArrayList<>();
        for (String t : titles) {
            list.add(t);
        }
        return list;
    }

    private static List<String> titlesOf(List<? extends com.agappsproduction.finanziere.model.MyEntity> entities) {
        List<String> list = new ArrayList<>();
        for (com.agappsproduction.finanziere.model.MyEntity e : entities) {
            list.add(e.title);
        }
        return list;
    }
}
