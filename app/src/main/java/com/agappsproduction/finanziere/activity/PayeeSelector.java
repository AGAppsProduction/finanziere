package com.agappsproduction.finanziere.activity;

import android.app.Activity;
import android.widget.ArrayAdapter;
import android.widget.ListAdapter;

import java.util.List;

import com.agappsproduction.finanziere.R;
import com.agappsproduction.finanziere.db.MyEntityManager;
import com.agappsproduction.finanziere.model.Payee;
import com.agappsproduction.finanziere.utils.MyPreferences;
import com.agappsproduction.finanziere.utils.TransactionUtils;

import org.jetbrains.annotations.Nullable;

public class PayeeSelector<A extends AbstractActivity> extends MyEntitySelector<Payee,A> {

    public PayeeSelector(A activity, MyEntityManager em, ActivityLayout x) {
        this(activity, em, x, R.string.no_payee);
    }

    public PayeeSelector(A activity, MyEntityManager em, ActivityLayout x, int emptyId) {
        super(Payee.class, activity, em, x, MyPreferences.isShowPayee(activity),
                R.id.payee, R.id.payee_add, R.id.payee_clear, R.string.payee, emptyId,
                R.id.payee_show_list, R.id.payee_close_filter, R.id.payee_show_filter, MyEntitySelector.REQUEST_PAYEE);
    }

    @Override
    protected Class getEditActivityClass() {
        return PayeeActivity.class;
    }

    @Override
    protected List<Payee> fetchEntities(MyEntityManager em) {
        return em.getAllActivePayeeList();
    }

    @Override
    protected ArrayAdapter<Payee> createFilterAdapter() {
        return TransactionUtils.payeeFilterAdapter(getActivity(), getEm());
    }

    @Override
    protected boolean isRecentPickConfigured() {
        return MyPreferences.isPayeeSelectorRecent(getActivity());
    }

    @Override
    protected String getRecentTransactionColumn() {
        return "payee_id";
    }

    @Override
    protected boolean isListPickConfigured() {
        return MyPreferences.isPayeeSelectorList(getActivity());
    }

    @Nullable
    @Override
    protected ListAdapter createAdapter(@Nullable Activity activity, @Nullable List<? extends Payee> entities) {
       return TransactionUtils.createPayeeAdapter(activity, entities);
    }
}
