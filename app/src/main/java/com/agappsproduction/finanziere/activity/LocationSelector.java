package com.agappsproduction.finanziere.activity;

import android.app.Activity;
import android.widget.ArrayAdapter;
import android.widget.ListAdapter;

import java.util.List;

import com.agappsproduction.finanziere.R;
import com.agappsproduction.finanziere.db.DatabaseAdapter;
import com.agappsproduction.finanziere.db.MyEntityManager;
import com.agappsproduction.finanziere.model.MyLocation;
import com.agappsproduction.finanziere.utils.MyPreferences;
import com.agappsproduction.finanziere.utils.TransactionUtils;

import org.jetbrains.annotations.Nullable;

public class LocationSelector<A extends AbstractActivity> extends MyEntitySelector<MyLocation, A> {

    public LocationSelector(A activity, DatabaseAdapter db, ActivityLayout x) {
        this(activity, db, x, R.string.current_location);
    }

    public LocationSelector(A activity, DatabaseAdapter db, ActivityLayout x, int emptyId) {
        super(MyLocation.class, activity, db, x, MyPreferences.isShowLocation(activity),
                R.id.location, R.id.location_add, R.id.location_clear, R.string.location, emptyId,
                R.id.location_show_list, R.id.location_close_filter, R.id.location_show_filter, MyEntitySelector.REQUEST_LOCATION);
    }

    @Override
    protected Class getEditActivityClass() {
        return LocationActivity.class;
    }

    @Override
    protected List<MyLocation> fetchEntities(MyEntityManager em) {
        return em.getActiveLocationsList(true);
    }

    @Override
    protected ArrayAdapter<MyLocation> createFilterAdapter() {
        return TransactionUtils.locationFilterAdapter(getActivity(), getEm());
    }

    @Override
    protected boolean isRecentPickConfigured() {
        return MyPreferences.isLocationSelectorRecent(getActivity());
    }

    @Override
    protected String getRecentTransactionColumn() {
        return "location_id";
    }

    @Override
    protected boolean isListPickConfigured() {
        return MyPreferences.isLocationSelectorList(getActivity());
    }

    @Nullable
    @Override
    protected ListAdapter createAdapter(@Nullable Activity activity, @Nullable List<? extends MyLocation> entities) {
        return TransactionUtils.createLocationAdapter(activity, entities);
    }
}
