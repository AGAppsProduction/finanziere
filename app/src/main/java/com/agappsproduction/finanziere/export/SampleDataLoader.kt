package com.agappsproduction.finanziere.export

import com.agappsproduction.finanziere.db.DatabaseAdapter
import com.agappsproduction.finanziere.model.Account
import com.agappsproduction.finanziere.model.AccountType
import com.agappsproduction.finanziere.model.Budget
import com.agappsproduction.finanziere.model.Category
import com.agappsproduction.finanziere.model.Currency
import com.agappsproduction.finanziere.model.Payee
import com.agappsproduction.finanziere.model.Transaction
import com.agappsproduction.finanziere.model.TransactionStatus
import com.agappsproduction.finanziere.utils.RecurUtils
import java.util.Calendar

/**
 * Adds a small set of made-up accounts, categories and transactions so that a fresh install
 * can be explored (and photographed for the store) without typing everything in first.
 * Amounts are in minor units (cents); expenses are negative.
 */
object SampleDataLoader {

    private const val DAY_MS = 24L * 60 * 60 * 1000

    private class Cats(
        val salary: Category, val interest: Category,
        val groceries: Category, val restaurants: Category, val food: Category,
        val fuel: Category, val publicTransport: Category,
        val rent: Category, val utilities: Category,
        val leisure: Category, val health: Category, val shopping: Category
    )

    fun load(db: DatabaseAdapter): Int {
        val currency = Currency.getDefaultCurrency(db) ?: createCurrency(db)

        val wallet = account(db, "Wallet", AccountType.CASH, currency, 18000)
        val checking = account(db, "Checking account", AccountType.BANK, currency, 240000)
        val savings = account(db, "Savings", AccountType.BANK, currency, 1250000)

        val c = categories(db)
        var count = 0

        fun tx(daysAgo: Int, hour: Int, from: Account, category: Category, amount: Long, payee: String?, note: String?) {
            val t = Transaction()
            t.fromAccountId = from.id
            t.fromAmount = amount
            t.categoryId = category.id
            t.dateTime = at(daysAgo, hour)
            t.note = note
            t.status = if (daysAgo > 7) TransactionStatus.CL else TransactionStatus.UR
            t.splits = ArrayList()
            if (payee != null) {
                t.payeeId = db.findOrInsertEntityByTitle(Payee::class.java, payee).id
            }
            db.insertOrUpdate(t, emptyList())
            count++
        }

        // two months of income and fixed costs
        for (m in 0..2) {
            val base = m * 30
            tx(base + 27, 9, checking, c.salary, 285000, "Employer", "Salary")
            tx(base + 25, 10, checking, c.rent, -95000, "Landlord", "Rent")
            tx(base + 22, 18, checking, c.utilities, -8450, "City Energy", "Electricity and water")
            tx(base + 21, 12, checking, c.utilities, -3200, "NetCo", "Internet")
        }
        tx(40, 8, savings, c.interest, 1830, "Bank", "Interest")
        tx(10, 8, savings, c.interest, 1795, "Bank", "Interest")

        // everyday spending over the last weeks
        tx(1, 18, checking, c.groceries, -6420, "Fresh Market", null)
        tx(2, 13, wallet, c.restaurants, -1450, "Corner Cafe", "Lunch")
        tx(3, 8, wallet, c.publicTransport, -2000, "City Transit", "Weekly ticket")
        tx(4, 19, checking, c.groceries, -3875, "Fresh Market", null)
        tx(5, 20, checking, c.leisure, -1599, "StreamBox", "Monthly subscription")
        tx(6, 17, checking, c.fuel, -5210, "Fuel Station", null)
        tx(8, 11, checking, c.health, -2450, "Green Pharmacy", null)
        tx(9, 19, checking, c.restaurants, -4800, "Bella Pasta", "Dinner with friends")
        tx(11, 16, checking, c.shopping, -7990, "Sport Shop", "Running shoes")
        tx(12, 18, checking, c.groceries, -5260, "Fresh Market", null)
        tx(14, 9, wallet, c.publicTransport, -2000, "City Transit", "Weekly ticket")
        tx(15, 21, checking, c.leisure, -1800, "Cinema", "Movie night")
        tx(17, 17, checking, c.fuel, -4980, "Fuel Station", null)
        tx(18, 18, checking, c.groceries, -4115, "Fresh Market", null)
        tx(20, 13, wallet, c.restaurants, -1200, "Corner Cafe", "Lunch")
        tx(23, 15, checking, c.shopping, -3490, "Home Store", "Kitchen towels")
        tx(26, 18, checking, c.groceries, -5870, "Fresh Market", null)
        tx(31, 17, checking, c.fuel, -5330, "Fuel Station", null)
        tx(33, 19, checking, c.restaurants, -3950, "Bella Pasta", null)
        tx(36, 18, checking, c.groceries, -6100, "Fresh Market", null)
        tx(44, 12, checking, c.health, -6000, "Dental Clinic", "Check-up")
        tx(47, 18, checking, c.groceries, -5575, "Fresh Market", null)

        // transfers to savings and cash withdrawals
        transfer(db, checking, savings, 30000, 3)
        transfer(db, checking, savings, 30000, 33)
        transfer(db, checking, wallet, 10000, 13)
        count += 3

        // one payment that is due soon
        val due = Transaction()
        due.fromAccountId = checking.id
        due.fromAmount = -12000
        due.categoryId = c.health.id
        due.dateTime = at(-5, 9)
        due.note = "Car insurance"
        due.splits = ArrayList()
        due.payeeId = db.findOrInsertEntityByTitle(Payee::class.java, "Safe Insurance").id
        due.setAsScheduled()
        db.insertOrUpdate(due, emptyList())

        // a monthly budget for food
        val budget = Budget()
        budget.title = "Food"
        budget.currency = currency
        budget.amount = -45000
        budget.categories = "${c.food.id}"
        budget.includeSubcategories = true
        // one period that started two weeks ago and ends in about two weeks, so it covers the sample spending
        val period = RecurUtils.NoRecur()
        period.startDate = at(14, 0)
        period.period = RecurUtils.RecurPeriod.STOPS_ON_DATE
        period.periodParam = at(-16, 23)
        budget.recur = period.toString()
        db.insertBudget(budget)

        return count
    }

    private fun createCurrency(db: DatabaseAdapter): Currency {
        val c = Currency()
        c.name = "USD"
        c.title = "American Dollar"
        c.symbol = "$"
        c.decimals = 2
        c.decimalSeparator = "'.'"
        c.groupSeparator = "','"
        c.isDefault = true
        c.id = db.saveOrUpdate(c)
        return c
    }

    private fun account(db: DatabaseAdapter, title: String, type: AccountType, currency: Currency, total: Long): Account {
        val a = Account()
        a.title = title
        a.type = type.name
        a.currency = currency
        a.creationDate = at(95, 8)
        a.id = db.saveAccount(a)
        // like the account screen does: the opening balance is a transaction, so running balances stay consistent
        val opening = Transaction()
        opening.fromAccountId = a.id
        opening.categoryId = 0
        opening.note = "Opening amount ($title)"
        opening.fromAmount = total
        opening.dateTime = at(95, 8)
        opening.splits = ArrayList()
        db.insertOrUpdate(opening, emptyList())
        return a
    }

    private fun category(db: DatabaseAdapter, title: String, parent: Category? = null, income: Boolean = false): Category {
        val c = Category()
        c.title = title
        c.parent = parent
        if (income) c.makeThisCategoryIncome()
        c.id = db.insertOrUpdate(c, null)
        return c
    }

    private fun categories(db: DatabaseAdapter): Cats {
        val salary = category(db, "Salary", income = true)
        val interest = category(db, "Interest", income = true)
        val food = category(db, "Food")
        val groceries = category(db, "Groceries", food)
        val restaurants = category(db, "Restaurants and cafes", food)
        val transport = category(db, "Transport")
        val fuel = category(db, "Fuel", transport)
        val publicTransport = category(db, "Public transport", transport)
        val home = category(db, "Home")
        val rent = category(db, "Rent", home)
        val utilities = category(db, "Utilities", home)
        return Cats(
            salary, interest, groceries, restaurants, food, fuel, publicTransport, rent, utilities,
            category(db, "Leisure"), category(db, "Health"), category(db, "Shopping")
        )
    }

    private fun transfer(db: DatabaseAdapter, from: Account, to: Account, amount: Long, daysAgo: Int) {
        val t = Transaction()
        t.fromAccountId = from.id
        t.toAccountId = to.id
        t.fromAmount = -amount
        t.toAmount = amount
        t.dateTime = at(daysAgo, 12)
        t.status = TransactionStatus.CL
        t.splits = ArrayList()
        db.insertOrUpdate(t, emptyList())
    }

    private fun at(daysAgo: Int, hour: Int): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis - daysAgo * DAY_MS
    }
}
