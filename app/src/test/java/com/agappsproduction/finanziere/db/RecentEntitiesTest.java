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
