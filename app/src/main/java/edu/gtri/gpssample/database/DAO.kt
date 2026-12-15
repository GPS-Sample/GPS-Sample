/*
 * Copyright (C) 2022-2025 Georgia Tech Research Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * See the LICENSE file for the full license text.
*/

package edu.gtri.gpssample.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log
import edu.gtri.gpssample.database.models.Image
import java.util.*
import androidx.core.database.sqlite.transaction

class DAO(private var context: Context, name: String?, factory: SQLiteDatabase.CursorFactory?, version: Int )
    : SQLiteOpenHelper( context, DATABASE_NAME, factory, DATABASE_VERSION )
{
    override fun onCreate( db: SQLiteDatabase )
    {
        try {
            val createTableUser = ("CREATE TABLE " +
                    TABLE_USER + "(" +
                    COLUMN_UUID + COLUMN_UUID_TYPE + "," +
                    ColumnBinding.generateColumnDefs(UserDAO.columnBindings ) +
                    ") WITHOUT ROWID")
            db.execSQL(createTableUser)

            val createTableConfig = ("CREATE TABLE " +
                    TABLE_CONFIG + "(" +
                    COLUMN_UUID + COLUMN_UUID_TYPE + "," +
                    ColumnBinding.generateColumnDefs(ConfigDAO.columnBindings ) + "," +
                    "FOREIGN KEY($COLUMN_ENUM_AREA_UUID) REFERENCES $TABLE_ENUM_AREA($COLUMN_UUID)" + "," +
                    "FOREIGN KEY($COLUMN_STUDY_UUID) REFERENCES $TABLE_STUDY($COLUMN_UUID)" +
                    ") WITHOUT ROWID")
            db.execSQL(createTableConfig)

            val createTableEnumArea = ("CREATE TABLE " +
                    TABLE_ENUM_AREA + "(" +
                    COLUMN_UUID + COLUMN_UUID_TYPE + "," +
                    ColumnBinding.generateColumnDefs(EnumAreaDAO.columnBindings ) + "," +
                    "FOREIGN KEY($COLUMN_CONFIG_UUID) REFERENCES $TABLE_CONFIG($COLUMN_UUID)" + "," +
                    "FOREIGN KEY($COLUMN_ENUMERATION_TEAM_UUID) REFERENCES $TABLE_ENUMERATION_TEAM($COLUMN_UUID)" + "," +
                    "FOREIGN KEY($COLUMN_COLLECTION_TEAM_UUID) REFERENCES $TABLE_COLLECTION_TEAM($COLUMN_UUID)" +
                    ") WITHOUT ROWID")
            db.execSQL(createTableEnumArea)

            val createTableStudy = ("CREATE TABLE " +
                    TABLE_STUDY + "(" +
                    COLUMN_UUID + COLUMN_UUID_TYPE + "," +
                    ColumnBinding.generateColumnDefs(StudyDAO.columnBindings ) +
                    ") WITHOUT ROWID")
            db.execSQL(createTableStudy)

            val createTableStrata = ("CREATE TABLE " +
                    TABLE_STRATA + "(" +
                    COLUMN_UUID + COLUMN_UUID_TYPE + "," +
                    ColumnBinding.generateColumnDefs(StrataDAO.columnBindings ) +
                    ") WITHOUT ROWID")
            db.execSQL(createTableStrata)

            val createTableField = ("CREATE TABLE " +
                    TABLE_FIELD + "(" +
                    COLUMN_UUID + COLUMN_UUID_TYPE + "," +
                    ColumnBinding.generateColumnDefs(FieldDAO.columnBindings ) + "," +
                    "FOREIGN KEY($COLUMN_STUDY_UUID) REFERENCES $TABLE_STUDY($COLUMN_UUID)" +
                    ") WITHOUT ROWID")
            db.execSQL(createTableField)

            val createTableFieldOption = ("CREATE TABLE " +
                    TABLE_FIELD_OPTION + "(" +
                    COLUMN_UUID + COLUMN_UUID_TYPE + "," +
                    ColumnBinding.generateColumnDefs(FieldOptionDAO.columnBindings ) +
                    ") WITHOUT ROWID")
            db.execSQL(createTableFieldOption)

            val createTableRule = ("CREATE TABLE " +
                    TABLE_RULE + "(" +
                    COLUMN_UUID + COLUMN_UUID_TYPE + "," +
                    ColumnBinding.generateColumnDefs(RuleDAO.columnBindings ) + "," +
                    "FOREIGN KEY($COLUMN_FILTEROPERATOR_UUID) REFERENCES $TABLE_FILTEROPERATOR($COLUMN_UUID)" + "," +
                    "FOREIGN KEY($COLUMN_FIELD_UUID) REFERENCES $TABLE_FIELD($COLUMN_UUID)" +
                    ") WITHOUT ROWID")
            db.execSQL(createTableRule)

            val createTableFilter = ("CREATE TABLE " +
                    TABLE_FILTER + "(" +
                    COLUMN_UUID + COLUMN_UUID_TYPE + "," +
                    ColumnBinding.generateColumnDefs(FilterDAO.columnBindings ) + "," +
                    "FOREIGN KEY($COLUMN_STUDY_UUID) REFERENCES $TABLE_STUDY($COLUMN_UUID)" +
                    ") WITHOUT ROWID")
            db.execSQL(createTableFilter)

            val createTableFilterOperator = ("CREATE TABLE " +
                    TABLE_FILTEROPERATOR + " (" +
                    COLUMN_UUID + COLUMN_UUID_TYPE + "," +
                    COLUMN_FILTEROPERATOR_ORDER + " INTEGER NOT NULL " + "," +
                    COLUMN_CONNECTOR +  " INTEGER " + "," +
                    COLUMN_FILTER_UUID + " TEXT " + "," +
                    COLUMN_FIRST_RULE_UUID +   " TEXT " + "," +
                    COLUMN_SECOND_RULE_UUID +  " TEXT " + "," +
                    "FOREIGN KEY($COLUMN_FILTER_UUID) REFERENCES $TABLE_FILTER($COLUMN_UUID)" + "," +
                    "FOREIGN KEY($COLUMN_FIRST_RULE_UUID) REFERENCES $TABLE_RULE($COLUMN_UUID)" + "," +
                    "FOREIGN KEY($COLUMN_SECOND_RULE_UUID) REFERENCES $TABLE_RULE($COLUMN_UUID)" +
                    ") WITHOUT ROWID")
            db.execSQL(createTableFilterOperator)

            val createTableEnumerationTeam = ("CREATE TABLE " +
                    TABLE_ENUMERATION_TEAM + "(" +
                    COLUMN_UUID + COLUMN_UUID_TYPE + "," +
                    ColumnBinding.generateColumnDefs(EnumerationTeamDAO.columnBindings ) + "," +
                    "FOREIGN KEY($COLUMN_ENUM_AREA_UUID) REFERENCES $TABLE_ENUM_AREA($COLUMN_UUID)" +
                    ") WITHOUT ROWID")
            db.execSQL(createTableEnumerationTeam)

            val createTableCollectionTeam = ("CREATE TABLE " +
                    TABLE_COLLECTION_TEAM + "(" +
                    COLUMN_UUID + COLUMN_UUID_TYPE + "," +
                    ColumnBinding.generateColumnDefs(CollectionTeamDAO.columnBindings ) + "," +
                    "FOREIGN KEY($COLUMN_ENUM_AREA_UUID) REFERENCES $TABLE_ENUM_AREA($COLUMN_UUID)" +
                    ") WITHOUT ROWID")
            db.execSQL(createTableCollectionTeam)

            val createTableLocation = ("CREATE TABLE " +
                    TABLE_LOCATION + "(" +
                    COLUMN_UUID + COLUMN_UUID_TYPE + "," +
                    ColumnBinding.generateColumnDefs(LocationDAO.columnBindings ) +
                    ") WITHOUT ROWID")
            db.execSQL(createTableLocation)

            val createTableEnumerationItem = ("CREATE TABLE " +
                    TABLE_ENUMERATION_ITEM + "(" +
                    COLUMN_UUID + COLUMN_UUID_TYPE + "," +
                    ColumnBinding.generateColumnDefs(EnumerationItemDAO.columnBindings ) + "," +
                    "FOREIGN KEY($COLUMN_LOCATION_UUID) REFERENCES $TABLE_LOCATION($COLUMN_UUID)" +
                    ") WITHOUT ROWID")
            db.execSQL(createTableEnumerationItem)

            val createTableFieldData = ("CREATE TABLE " +
                    TABLE_FIELD_DATA + "(" +
                    COLUMN_UUID + COLUMN_UUID_TYPE + "," +
                    ColumnBinding.generateColumnDefs(FieldDataDAO.columnBindings ) + "," +
                    "FOREIGN KEY($COLUMN_FIELD_UUID) REFERENCES $TABLE_FIELD($COLUMN_UUID)" +
                    ") WITHOUT ROWID")
            db.execSQL(createTableFieldData)

            val createTableFieldDataOption = ("CREATE TABLE " +
                    TABLE_FIELD_DATA_OPTION + "(" +
                    COLUMN_UUID + COLUMN_UUID_TYPE + "," +
                    ColumnBinding.generateColumnDefs(FieldDataOptionDAO.columnBindings ) +
                    ") WITHOUT ROWID")
            db.execSQL(createTableFieldDataOption)

            val createTableLatLon = ("CREATE TABLE " +
                    TABLE_LAT_LON + "(" +
                    COLUMN_UUID + COLUMN_UUID_TYPE + "," +
                    ColumnBinding.generateColumnDefs(LatLonDAO.columnBindings ) +
                    ") WITHOUT ROWID")
            db.execSQL(createTableLatLon)

            val createTableMapTileRegion = ("CREATE TABLE " +
                    TABLE_MAP_TILE_REGION + "(" +
                    COLUMN_UUID + COLUMN_UUID_TYPE + "," +
                    ColumnBinding.generateColumnDefs(MapTileRegionDAO.columnBindings ) + "," +
                    "FOREIGN KEY($COLUMN_ENUM_AREA_UUID) REFERENCES $TABLE_ENUM_AREA($COLUMN_UUID)" +
                    ") WITHOUT ROWID")
            db.execSQL(createTableMapTileRegion)

            val createTableBreadcrumb = ("CREATE TABLE " +
                    TABLE_BREADCRUMB + "(" +
                    COLUMN_UUID + COLUMN_UUID_TYPE + "," +
                    ColumnBinding.generateColumnDefs(BreadcrumbDAO.columnBindings ) +
                    ") WITHOUT ROWID")
            db.execSQL(createTableBreadcrumb)

            // connector tables

            val createConnectorTableConfigStudy = ("CREATE TABLE " +
                    CONNECTOR_TABLE_CONFIG__STUDY + "(" +
                    COLUMN_CID + COLUMN_CID_TYPE + "," +
                    COLUMN_CONFIG_UUID + " TEXT NOT NULL" + "," +
                    COLUMN_STUDY_UUID + " TEXT NOT NULL" + "," +
                    "FOREIGN KEY($COLUMN_CONFIG_UUID) REFERENCES $TABLE_CONFIG($COLUMN_UUID)" + "," +
                    "FOREIGN KEY($COLUMN_STUDY_UUID) REFERENCES $TABLE_STUDY($COLUMN_UUID)" +
                    ")")
            db.execSQL(createConnectorTableConfigStudy)

            val createConnectorTableField__FieldOption = ("CREATE TABLE " +
                    CONNECTOR_TABLE_FIELD__FIELD_OPTION + "(" +
                    COLUMN_CID + COLUMN_CID_TYPE + "," +
                    COLUMN_FIELD_UUID + " TEXT" + "," +
                    COLUMN_FIELD_OPTION_UUID + " TEXT" + "," +
                    "FOREIGN KEY($COLUMN_FIELD_UUID) REFERENCES $TABLE_FIELD($COLUMN_UUID)" + "," +
                    "FOREIGN KEY($COLUMN_FIELD_OPTION_UUID) REFERENCES $TABLE_FIELD_OPTION($COLUMN_UUID)" +
                    ")")
            db.execSQL(createConnectorTableField__FieldOption)

            val createConnectorTableLocationEnumArea = ("CREATE TABLE " +
                    CONNECTOR_TABLE_LOCATION__ENUM_AREA + "(" +
                    COLUMN_CID + COLUMN_CID_TYPE + "," +
                    COLUMN_LOCATION_UUID + " TEXT" + "," +
                    COLUMN_ENUM_AREA_UUID + " TEXT" + "," +
                    "FOREIGN KEY($COLUMN_LOCATION_UUID) REFERENCES $TABLE_LOCATION($COLUMN_UUID)" + "," +
                    "FOREIGN KEY($COLUMN_ENUM_AREA_UUID) REFERENCES $TABLE_ENUM_AREA($COLUMN_UUID)" + "," +
                    "UNIQUE ($COLUMN_LOCATION_UUID, $COLUMN_ENUM_AREA_UUID)" +
                    ")")
            db.execSQL(createConnectorTableLocationEnumArea)

            val createConnectorTableLocationConfig = ("CREATE TABLE " +
                    CONNECTOR_TABLE_LOCATION__CONFIG + "(" +
                    COLUMN_CID + COLUMN_CID_TYPE + "," +
                    COLUMN_LOCATION_UUID + " TEXT" + "," +
                    COLUMN_CONFIG_UUID + " TEXT" + "," +
                    "FOREIGN KEY($COLUMN_LOCATION_UUID) REFERENCES $TABLE_LOCATION($COLUMN_UUID)" + "," +
                    "FOREIGN KEY($COLUMN_CONFIG_UUID) REFERENCES $TABLE_CONFIG($COLUMN_UUID)" + "," +
                    "UNIQUE ($COLUMN_LOCATION_UUID, $COLUMN_CONFIG_UUID)" +
                    ")")
            db.execSQL(createConnectorTableLocationConfig)

            val createConnectorTableLocationEnumerationTeam = ("CREATE TABLE " +
                    CONNECTOR_TABLE_LOCATION__ENUMERATION_TEAM + "(" +
                    COLUMN_CID + COLUMN_CID_TYPE + "," +
                    COLUMN_LOCATION_UUID + " TEXT" + "," +
                    COLUMN_ENUMERATION_TEAM_UUID + " TEXT" + "," +
                    "FOREIGN KEY($COLUMN_LOCATION_UUID) REFERENCES $TABLE_LOCATION($COLUMN_UUID)" + "," +
                    "FOREIGN KEY($COLUMN_ENUMERATION_TEAM_UUID) REFERENCES $TABLE_ENUMERATION_TEAM($COLUMN_UUID)" + "," +
                    "UNIQUE ($COLUMN_LOCATION_UUID, $COLUMN_ENUMERATION_TEAM_UUID)" +
                    ")")
            db.execSQL(createConnectorTableLocationEnumerationTeam)

            val createConnectorTableLocationCollectionTeam = ("CREATE TABLE " +
                    CONNECTOR_TABLE_LOCATION__COLLECTION_TEAM + "(" +
                    COLUMN_CID + COLUMN_CID_TYPE + "," +
                    COLUMN_LOCATION_UUID + " TEXT" + "," +
                    COLUMN_COLLECTION_TEAM_UUID + " TEXT" + "," +
                    "FOREIGN KEY($COLUMN_LOCATION_UUID) REFERENCES $TABLE_LOCATION($COLUMN_UUID)" + "," +
                    "FOREIGN KEY($COLUMN_COLLECTION_TEAM_UUID) REFERENCES $TABLE_COLLECTION_TEAM($COLUMN_UUID)" + "," +
                    "UNIQUE ($COLUMN_LOCATION_UUID, $COLUMN_COLLECTION_TEAM_UUID)" +
                    ")")
            db.execSQL(createConnectorTableLocationCollectionTeam)

            val createConnectorTableFieldData__FieldDataOption = ("CREATE TABLE " +
                    CONNECTOR_TABLE_FIELD_DATA__FIELD_DATA_OPTION + "(" +
                    COLUMN_CID + COLUMN_CID_TYPE + "," +
                    COLUMN_FIELD_DATA_UUID + " TEXT" + "," +
                    COLUMN_FIELD_DATA_OPTION_UUID + " TEXT" + "," +
                    "FOREIGN KEY($COLUMN_FIELD_DATA_UUID) REFERENCES $TABLE_FIELD_DATA($COLUMN_UUID)" + "," +
                    "FOREIGN KEY($COLUMN_FIELD_DATA_OPTION_UUID) REFERENCES $TABLE_FIELD_DATA_OPTION($COLUMN_UUID)" +
                    ")")
            db.execSQL(createConnectorTableFieldData__FieldDataOption)

            val createConnectorTableRule__FieldDataOption = ("CREATE TABLE " +
                    CONNECTOR_TABLE_RULE__FIELD_DATA_OPTION + "(" +
                    COLUMN_CID + COLUMN_CID_TYPE + "," +
                    COLUMN_RULE_UUID + " TEXT" + "," +
                    COLUMN_FIELD_DATA_OPTION_UUID + " INTEGER" + "," +
                    "FOREIGN KEY($COLUMN_RULE_UUID) REFERENCES $TABLE_RULE($COLUMN_UUID)" + "," +
                    "FOREIGN KEY($COLUMN_FIELD_DATA_OPTION_UUID) REFERENCES $TABLE_FIELD_DATA_OPTION($COLUMN_UUID)" +
                    ")")
            db.execSQL(createConnectorTableRule__FieldDataOption)

            val createConnectorTableEnumAreaLatLon = ("CREATE TABLE " +
                    CONNECTOR_TABLE_ENUM_AREA__LAT_LON + "(" +
                    COLUMN_CID + COLUMN_CID_TYPE + "," +
                    COLUMN_ENUM_AREA_UUID + " TEXT " + "," +
                    COLUMN_LAT_LON_UUID + " TEXT " + "," +
                    "FOREIGN KEY($COLUMN_ENUM_AREA_UUID) REFERENCES $TABLE_ENUM_AREA($COLUMN_UUID)" + "," +
                    "FOREIGN KEY($COLUMN_LAT_LON_UUID) REFERENCES $TABLE_LAT_LON($COLUMN_UUID)" + "," +
                    "UNIQUE ($COLUMN_ENUM_AREA_UUID, $COLUMN_LAT_LON_UUID)" +
                    ")")
            db.execSQL(createConnectorTableEnumAreaLatLon)

            val createConnectorTableEnumerationTeamLatLon = ("CREATE TABLE " +
                    CONNECTOR_TABLE_ENUMERATION_TEAM__LAT_LON + "(" +
                    COLUMN_CID + COLUMN_CID_TYPE + "," +
                    COLUMN_ENUMERATION_TEAM_UUID + " TEXT " + "," +
                    COLUMN_LAT_LON_UUID + " TEXT " + "," +
                    "FOREIGN KEY($COLUMN_ENUMERATION_TEAM_UUID) REFERENCES $TABLE_ENUMERATION_TEAM($COLUMN_UUID)" + "," +
                    "FOREIGN KEY($COLUMN_LAT_LON_UUID) REFERENCES $TABLE_LAT_LON($COLUMN_UUID)" + "," +
                    "UNIQUE ($COLUMN_ENUMERATION_TEAM_UUID, $COLUMN_LAT_LON_UUID)" +
                    ")")
            db.execSQL(createConnectorTableEnumerationTeamLatLon)

            val createConnectorTableCollectionTeamLatLon = ("CREATE TABLE " +
                    CONNECTOR_TABLE_COLLECTION_TEAM__LAT_LON + "(" +
                    COLUMN_CID + COLUMN_CID_TYPE + "," +
                    COLUMN_COLLECTION_TEAM_UUID + " TEXT " + "," +
                    COLUMN_LAT_LON_UUID + " TEXT " + "," +
                    "FOREIGN KEY($COLUMN_COLLECTION_TEAM_UUID) REFERENCES $TABLE_COLLECTION_TEAM($COLUMN_UUID)" + "," +
                    "FOREIGN KEY($COLUMN_LAT_LON_UUID) REFERENCES $TABLE_LAT_LON($COLUMN_UUID)" + "," +
                    "UNIQUE ($COLUMN_COLLECTION_TEAM_UUID, $COLUMN_LAT_LON_UUID)" +
                    ")")
            db.execSQL(createConnectorTableCollectionTeamLatLon)

            createIndexes( db )
        }
        catch(ex: Exception)
        {
            Log.d("xxx", ex.stackTraceToString())
        }
    }

    fun createIndexes( db: SQLiteDatabase )
    {
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_enumeration_item_location ON $TABLE_ENUMERATION_ITEM($COLUMN_LOCATION_UUID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_field_data_enum_item ON $TABLE_FIELD_DATA($COLUMN_ENUMERATION_ITEM_UUID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_field_data_option_link_field_data ON $CONNECTOR_TABLE_FIELD_DATA__FIELD_DATA_OPTION($COLUMN_FIELD_DATA_UUID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_field_data_option_link_option ON $CONNECTOR_TABLE_FIELD_DATA__FIELD_DATA_OPTION($COLUMN_FIELD_DATA_OPTION_UUID)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS idx_enum_area_lat_lon ON $CONNECTOR_TABLE_ENUM_AREA__LAT_LON($COLUMN_LAT_LON_UUID, $COLUMN_ENUM_AREA_UUID)")
    }

    override fun onOpen(db: SQLiteDatabase)
    {
        super.onOpen(db)

        createIndexes(db)
    }

    fun upsert( table: String, values: ContentValues ): Long
    {
        val uuid = values.getAsString(COLUMN_UUID) ?: throw IllegalArgumentException("UUID missing for upsert into $table")

        // 1. Try UPDATE first (fast path for existing rows)
        val updateResult = writableDatabase.update( table, values, "$COLUMN_UUID = ?", arrayOf(uuid))

        if (updateResult > 0) {
            return updateResult.toLong()
        }

        // 2. Insert if not exists
        val insertResult = writableDatabase.insert( table, null, values)

        return insertResult.toLong()
    }

    fun exists(table: String, column: String, value: String): Boolean
    {
        return readableDatabase.rawQuery("""SELECT 1 FROM $table WHERE $column = ? LIMIT 1""".trimIndent(),arrayOf(value)).use { it.moveToFirst() }
    }

    fun getExistingInfo( table: String, uuid: String, newVersion: String ): Pair<Boolean, Boolean>
    {
        val query = """
            SELECT ${DAO.COLUMN_VERSION}
            FROM ${table}
            WHERE ${DAO.COLUMN_UUID} = ?
            """.trimIndent()

        return readableDatabase.rawQuery(query, arrayOf(uuid)).use { cursor ->
            if (cursor.moveToFirst()) {
                val oldVersion = cursor.getString(0 )
//                if (oldVersion != newVersion)
//                {
//                    Log.d( "xxx", "oldVersion = ${oldVersion}")
//                    Log.d( "xxx", "newVersion = ${newVersion}")
//                }
                Pair(true, oldVersion != newVersion )
            } else {
                Pair(false, false)
            }
        }
    }

    fun loadVersionCache( table: String ) :  HashMap<String,String>
    {
        val hashMap = HashMap<String,String>()

        val query = "SELECT ${DAO.COLUMN_UUID}, ${DAO.COLUMN_VERSION} FROM $table"

        readableDatabase.rawQuery(query, null).use { cursor ->
            while (cursor.moveToNext())
            {
                hashMap[cursor.getString(0)] = cursor.getString(1)
            }
        }

        return hashMap
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int)
    {
        Log.d( "xxx", "oldVersion = $oldVersion" )
        Log.d( "xxx", "newVersion = $newVersion" )

        if (oldVersion == 314)
        {
            if (newVersion == 321)
            {
                migrateFrom314To321( db )
                Log.d( "xxx", "migrated from 314 to 321" )
            }
            else if (newVersion == 322)
            {
                migrateFrom314To321( db )
                migrateFrom321To322( db )
                Log.d( "xxx", "migrated from 314 to 322" )
            }
            else if (newVersion == 323)
            {
                migrateFrom314To321( db )
                migrateFrom321To322( db )
                migrateFrom322To323( db )
                Log.d( "xxx", "migrated from 314 to 323" )
            }
            else if (newVersion == 324)
            {
                migrateFrom314To321( db )
                migrateFrom321To322( db )
                migrateFrom322To323( db )
                migrateFrom323To324( db )
                Log.d( "xxx", "migrated from 314 to 324" )
            }
            else if (newVersion == 325)
            {
                migrateFrom314To321( db )
                migrateFrom321To322( db )
                migrateFrom322To323( db )
                migrateFrom323To324( db )
                migrateFrom324To325( db )
                Log.d( "xxx", "migrated from 314 to 325" )
            }
            else if (newVersion == 326)
            {
                migrateFrom314To321( db )
                migrateFrom321To322( db )
                migrateFrom322To323( db )
                migrateFrom323To324( db )
                migrateFrom324To325( db )
                migrateFrom325To326( db )
                Log.d( "xxx", "migrated from 314 to 326" )
            }
            else
            {
                dropAllTables( db )
            }
        }
        else if (oldVersion == 321)
        {
            if (newVersion == 322)
            {
                migrateFrom321To322( db )
                Log.d( "xxx", "migrated from 321 to 322" )
            }
            else if (newVersion == 323)
            {
                migrateFrom321To322( db )
                migrateFrom322To323( db )
                Log.d( "xxx", "migrated from 321 to 323" )
            }
            else if (newVersion == 324)
            {
                migrateFrom321To322( db )
                migrateFrom322To323( db )
                migrateFrom323To324( db )
                Log.d( "xxx", "migrated from 321 to 324" )
            }
            else if (newVersion == 325)
            {
                migrateFrom321To322( db )
                migrateFrom322To323( db )
                migrateFrom323To324( db )
                migrateFrom324To325( db )
                Log.d( "xxx", "migrated from 321 to 325" )
            }
            else if (newVersion == 326)
            {
                migrateFrom321To322( db )
                migrateFrom322To323( db )
                migrateFrom323To324( db )
                migrateFrom324To325( db )
                migrateFrom325To326( db )
                Log.d( "xxx", "migrated from 321 to 326" )
            }
            else
            {
                dropAllTables( db )
            }
        }
        else if (oldVersion == 322)
        {
            if (newVersion == 323)
            {
                migrateFrom322To323( db )
                Log.d( "xxx", "migrated from 322 to 323" )
            }
            else if (newVersion == 324)
            {
                migrateFrom322To323( db )
                migrateFrom323To324( db )
                Log.d( "xxx", "migrated from 322 to 324" )
            }
            else if (newVersion == 325)
            {
                migrateFrom322To323( db )
                migrateFrom323To324( db )
                migrateFrom324To325( db )
                Log.d( "xxx", "migrated from 322 to 325" )
            }
            else if (newVersion == 326)
            {
                migrateFrom322To323( db )
                migrateFrom323To324( db )
                migrateFrom324To325( db )
                migrateFrom325To326( db )
                Log.d( "xxx", "migrated from 322 to 326" )
            }
            else
            {
                dropAllTables( db )
            }
        }
        else if (oldVersion == 323)
        {
            if (newVersion == 324)
            {
                migrateFrom323To324( db )
                Log.d( "xxx", "migrated from 323 to 324" )
            }
            else if (newVersion == 325)
            {
                migrateFrom323To324( db )
                migrateFrom324To325( db )
                Log.d( "xxx", "migrated from 323 to 325" )
            }
            else if (newVersion == 326)
            {
                migrateFrom323To324( db )
                migrateFrom324To325( db )
                migrateFrom325To326( db )
                Log.d( "xxx", "migrated from 323 to 326" )
            }
            else
            {
                dropAllTables( db )
            }
        }
        else if (oldVersion == 324)
        {
            if (newVersion == 325)
            {
                migrateFrom324To325( db )
                Log.d( "xxx", "migrated from 324 to 325" )
            }
            if (newVersion == 326)
            {
                migrateFrom324To325( db )
                migrateFrom325To326( db )
                Log.d( "xxx", "migrated from 324 to 326" )
            }
            else
            {
                dropAllTables( db )
            }
        }
        else
        {
            dropAllTables( db )
        }
    }

    fun migrateFrom325To326(db: SQLiteDatabase)
    {
        db.transaction {
            try
            {
                val createConnectorTableLocationConfig = ("CREATE TABLE " +
                        CONNECTOR_TABLE_LOCATION__CONFIG + "(" +
                        COLUMN_CID + COLUMN_CID_TYPE + "," +
                        COLUMN_LOCATION_UUID + " TEXT" + "," +
                        COLUMN_CONFIG_UUID + " TEXT" + "," +
                        "FOREIGN KEY($COLUMN_LOCATION_UUID) REFERENCES $TABLE_LOCATION($COLUMN_UUID)" + "," +
                        "FOREIGN KEY($COLUMN_CONFIG_UUID) REFERENCES $TABLE_CONFIG($COLUMN_UUID)" + "," +
                        "UNIQUE ($COLUMN_LOCATION_UUID, $COLUMN_CONFIG_UUID)" +
                        ")")
                db.execSQL(createConnectorTableLocationConfig)

                // Add column for SelfWeighted SampleSize
                db.execSQL("ALTER TABLE $TABLE_ENUM_AREA ADD COLUMN $COLUMN_ENUM_AREA_SAMPLE_SIZE INTEGER DEFAULT 0")

                // Add new columns to the Study
                db.execSQL("ALTER TABLE $TABLE_STUDY ADD COLUMN $COLUMN_STUDY_MAX_REPLACEMENTS INTEGER DEFAULT 0")
                db.execSQL("ALTER TABLE $TABLE_STUDY ADD COLUMN $COLUMN_STUDY_SKIP_FIELD_UUID TEXT DEFAULT ''")
                db.execSQL("ALTER TABLE $TABLE_STUDY ADD COLUMN $COLUMN_STUDY_COLLECTION_APP TEXT DEFAULT ''")

                // Add new columns to the EnumerationItem
                db.execSQL("ALTER TABLE $TABLE_ENUMERATION_ITEM ADD COLUMN $COLUMN_ENUMERATION_ITEM_REPLACED_BY TEXT DEFAULT ''")
                db.execSQL("ALTER TABLE $TABLE_ENUMERATION_ITEM ADD COLUMN $COLUMN_ENUMERATION_ITEM_REPLACEMENT_FOR TEXT DEFAULT ''")
                db.execSQL("ALTER TABLE $TABLE_ENUMERATION_ITEM ADD COLUMN $COLUMN_ENUMERATION_ITEM_REPLACEMENT_REASON TEXT DEFAULT ''")
                db.execSQL("ALTER TABLE $TABLE_ENUMERATION_ITEM ADD COLUMN $COLUMN_ENUMERATION_ITEM_SAMPLE_INDEX INTEGER DEFAULT 0")

                // Update dbVersion in Config
                val newDbVersion = 326
                val contentValues = ContentValues().apply {
                    put(COLUMN_CONFIG_DB_VERSION, newDbVersion)
                }

                update(TABLE_CONFIG, contentValues, null, null)
            }
            catch (ex: Exception) {
                Log.d("xxx", "Migration from DB 325 to 326 FAILED: ${ex.message}")
                throw ex // optional: rethrow so Android knows migration failed
            }
        }
    }

    fun migrateFrom324To325(db: SQLiteDatabase)
    {
        db.transaction {
            try
            {
                // Add Version column to all tables
                db.execSQL("ALTER TABLE $TABLE_BREADCRUMB ADD COLUMN $COLUMN_VERSION TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE $TABLE_COLLECTION_TEAM " + "ADD COLUMN $COLUMN_VERSION TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE $TABLE_CONFIG ADD COLUMN $COLUMN_VERSION TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE $TABLE_ENUM_AREA ADD COLUMN $COLUMN_VERSION TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE $TABLE_ENUMERATION_ITEM ADD COLUMN $COLUMN_VERSION TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE $TABLE_ENUMERATION_TEAM ADD COLUMN $COLUMN_VERSION TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE $TABLE_FIELD ADD COLUMN $COLUMN_VERSION TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE $TABLE_FIELD_DATA ADD COLUMN $COLUMN_VERSION TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE $TABLE_FIELD_DATA_OPTION ADD COLUMN $COLUMN_VERSION TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE $TABLE_FIELD_OPTION ADD COLUMN $COLUMN_VERSION TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE $TABLE_LAT_LON ADD COLUMN $COLUMN_VERSION TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE $TABLE_LOCATION ADD COLUMN $COLUMN_VERSION TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE $TABLE_MAP_TILE_REGION ADD COLUMN $COLUMN_VERSION TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE $TABLE_RULE ADD COLUMN $COLUMN_VERSION TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE $TABLE_STRATA ADD COLUMN $COLUMN_VERSION TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE $TABLE_STUDY ADD COLUMN $COLUMN_VERSION TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE $TABLE_USER ADD COLUMN $COLUMN_VERSION TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `$TABLE_FILTER` ADD COLUMN $COLUMN_VERSION TEXT NOT NULL DEFAULT ''")

                // add creation_date to missing tables
                db.execSQL("ALTER TABLE $TABLE_FIELD_DATA_OPTION ADD COLUMN $COLUMN_CREATION_DATE INTEGER DEFAULT 0")
                db.execSQL("ALTER TABLE $TABLE_FIELD_OPTION ADD COLUMN $COLUMN_CREATION_DATE INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `$TABLE_FILTER` ADD COLUMN $COLUMN_CREATION_DATE INTEGER DEFAULT 0")
                db.execSQL("ALTER TABLE $TABLE_MAP_TILE_REGION ADD COLUMN $COLUMN_CREATION_DATE INTEGER DEFAULT 0")
                db.execSQL("ALTER TABLE $TABLE_RULE ADD COLUMN $COLUMN_CREATION_DATE INTEGER DEFAULT 0")
                db.execSQL("ALTER TABLE $TABLE_USER ADD COLUMN $COLUMN_CREATION_DATE INTEGER DEFAULT 0")

                // Config
                db.execSQL("ALTER TABLE $TABLE_CONFIG ADD COLUMN $COLUMN_CONFIG_IS_ARCHIVED INTEGER DEFAULT 0")
                db.execSQL("ALTER TABLE $TABLE_CONFIG ADD COLUMN $COLUMN_CONFIG_GEOFENCE_IS_ENABLED INTEGER DEFAULT 0")
                db.execSQL("ALTER TABLE $TABLE_CONFIG ADD COLUMN $COLUMN_CONFIG_GEOFENCE_BUFFER_VALUE INTEGER DEFAULT 5")
                db.execSQL("ALTER TABLE $TABLE_CONFIG ADD COLUMN $COLUMN_CONFIG_ALLOW_SUPERVISOR_EDITS INTEGER DEFAULT 1")

                // EnumerationItem - review/exclusion
                db.execSQL("ALTER TABLE $TABLE_ENUMERATION_ITEM ADD COLUMN $COLUMN_ENUMERATION_ITEM_REVIEW_STATUS TEXT DEFAULT 'Ignore'")
                db.execSQL("ALTER TABLE $TABLE_ENUMERATION_ITEM ADD COLUMN $COLUMN_ENUMERATION_ITEM_EXCLUSION_REASON TEXT DEFAULT ''")
                db.execSQL("ALTER TABLE $TABLE_ENUMERATION_ITEM ADD COLUMN $COLUMN_ENUMERATION_ITEM_EXCLUSION_NOTES TEXT DEFAULT ''")

                // Field
                db.execSQL("ALTER TABLE $TABLE_FIELD ADD COLUMN $COLUMN_FIELD_IS_COLLECTION_FIELD INTEGER DEFAULT 0")

                // Update dbVersion in Config
                val newDbVersion = 325
                val contentValues = ContentValues().apply {
                    put(COLUMN_CONFIG_DB_VERSION, newDbVersion)
                }

                update(TABLE_CONFIG, contentValues, null, null)
            }
            catch (ex: Exception) {
                Log.d("xxx", "Migration from DB 324 to 325 FAILED: ${ex.message}")
                throw ex // optional: rethrow so Android knows migration failed
            }
        }
    }

    fun migrateFrom323To324(db: SQLiteDatabase)
    {
        db.transaction {
            try {
                // Update EnumerationItem Table
                db.execSQL("ALTER TABLE $TABLE_ENUMERATION_ITEM ADD COLUMN $COLUMN_ENUMERATION_ITEM_ENUMERATION_ELIGIBLE_FOR_SUBSET_SAMPLING INTEGER DEFAULT 0")
                db.execSQL("ALTER TABLE $TABLE_ENUMERATION_ITEM ADD COLUMN $COLUMN_ENUMERATION_ITEM_SUBSET_SAMPLING_STATE TEXT DEFAULT 'None'")

                // Update Rule Table
                db.execSQL("ALTER TABLE $TABLE_RULE ADD COLUMN $COLUMN_RULE_IS_SUBSET_RULE INTEGER DEFAULT 0")

                // Update Study Table
                db.execSQL("ALTER TABLE $TABLE_STUDY ADD COLUMN $COLUMN_STUDY_SUBSET_SAMPLE_NAME TEXT DEFAULT ''")
                db.execSQL("ALTER TABLE $TABLE_STUDY ADD COLUMN $COLUMN_STUDY_SUBSET_SAMPLE_SIZE INTEGER DEFAULT 0")
                db.execSQL("ALTER TABLE $TABLE_STUDY ADD COLUMN $COLUMN_STUDY_SUBSET_SAMPLE_SIZE_INDEX INTEGER DEFAULT 0")

                // Update dbVersion in Config
                val newDbVersion = 324
                val contentValues = ContentValues().apply {
                    put(COLUMN_CONFIG_DB_VERSION, newDbVersion)
                }

                update(TABLE_CONFIG, contentValues, null, null)
            } catch (ex: Exception) {
                Log.d("xxx", "Migration from DB 323 to 324 FAILED: ${ex.message}")
                throw ex // optional: rethrow so Android knows migration failed
            }
        }
    }

    fun migrateFrom322To323(db: SQLiteDatabase)
    {
        db.transaction {
            try {
                // ----------------------------
                // 1. Update Breadcrumb table
                // ----------------------------
                execSQL("ALTER TABLE $TABLE_BREADCRUMB ADD COLUMN $COLUMN_ENUMERATION_TEAM_NAME TEXT DEFAULT ''")

                // ----------------------------
                // 2. Update dbVersion in Config
                // ----------------------------
                val newDbVersion = 323
                val contentValues = ContentValues().apply {
                    put(COLUMN_CONFIG_DB_VERSION, newDbVersion)
                }

                update(TABLE_CONFIG, contentValues, null, null)
            } catch (ex: Exception) {
                Log.d("xxx", "Migration from DB 322 to 323 FAILED: ${ex.message}")
                throw ex // optional: rethrow so Android knows migration failed
            }
        }
    }

    fun migrateFrom321To322(db: SQLiteDatabase)
    {
        db.beginTransaction()
        try {
            // ----------------------------
            // 1. Update EnumArea table
            // ----------------------------
            db.execSQL("ALTER TABLE $TABLE_ENUM_AREA ADD COLUMN $COLUMN_STRATA_UUID TEXT DEFAULT ''")

            // ----------------------------
            // 3. Create Strata table
            // ----------------------------
            val createTableStrata = """
            CREATE TABLE $TABLE_STRATA (
                $COLUMN_UUID $COLUMN_UUID_TYPE,                
                $COLUMN_CREATION_DATE INTEGER,
                $COLUMN_STUDY_UUID TEXT,
                $COLUMN_STRATA_NAME TEXT,
                $COLUMN_STRATA_SAMPLE_SIZE INTEGER,
                $COLUMN_STRATA_SAMPLE_TYPE_INDEX INTEGER
            ) WITHOUT ROWID
            """.trimIndent()
            db.execSQL(createTableStrata)

            // ----------------------------
            // 4. Update dbVersion in Config
            // ----------------------------
            val newDbVersion = 322
            val contentValues = ContentValues().apply {
                put(COLUMN_CONFIG_DB_VERSION, newDbVersion)
            }
            db.update(TABLE_CONFIG, contentValues, null, null)

            // ----------------------------
            // 5. Commit transaction
            // ----------------------------
            db.setTransactionSuccessful()
        } catch (ex: Exception) {
            Log.d("xxx", "Migration from DB 321 to 322 FAILED: ${ex.message}")
            throw ex // optional: rethrow so Android knows migration failed
        } finally {
            db.endTransaction()
        }
    }

    fun migrateFrom314To321(db: SQLiteDatabase)
    {
        db.beginTransaction()
        try {
            // ----------------------------
            // 1. Update Config table
            // ----------------------------
            db.execSQL("ALTER TABLE $TABLE_CONFIG ADD COLUMN $COLUMN_CONFIG_MAP_ENGINE_INDEX INTEGER DEFAULT 1")
            db.execSQL("ALTER TABLE $TABLE_CONFIG ADD COLUMN $COLUMN_CONFIG_VALID_USERS TEXT")
            db.execSQL("UPDATE $TABLE_CONFIG SET $COLUMN_CONFIG_VALID_USERS = '' WHERE $COLUMN_CONFIG_VALID_USERS IS NULL")

            // ----------------------------
            // 2. Migrate Location table
            // ----------------------------
            db.execSQL("ALTER TABLE $TABLE_LOCATION RENAME TO ${TABLE_LOCATION}_old")

            val createTableLocation = """
            CREATE TABLE $TABLE_LOCATION (
                $COLUMN_UUID $COLUMN_UUID_TYPE,
                $COLUMN_CREATION_DATE INTEGER,
                $COLUMN_TIME_ZONE INTEGER,
                $COLUMN_LOCATION_TYPE_ID INTEGER,
                $COLUMN_LOCATION_GPS_ACCURACY INTEGER,
                $COLUMN_LOCATION_LATITUDE REAL,
                $COLUMN_LOCATION_LONGITUDE REAL,
                $COLUMN_LOCATION_ALTITUDE REAL,
                $COLUMN_LOCATION_IS_LANDMARK INTEGER,
                $COLUMN_LOCATION_DESCRIPTION TEXT,
                $COLUMN_LOCATION_IMAGE_UUID TEXT,
                $COLUMN_LOCATION_IS_MULTI_FAMILY INTEGER,
                $COLUMN_LOCATION_PROPERTIES STRING
            ) WITHOUT ROWID
            """.trimIndent()
            db.execSQL(createTableLocation)

            // Copy data from old table
            db.execSQL("""
            INSERT INTO $TABLE_LOCATION (
                $COLUMN_UUID, $COLUMN_CREATION_DATE, $COLUMN_TIME_ZONE,
                $COLUMN_LOCATION_TYPE_ID, $COLUMN_LOCATION_GPS_ACCURACY,
                $COLUMN_LOCATION_LATITUDE, $COLUMN_LOCATION_LONGITUDE,
                $COLUMN_LOCATION_ALTITUDE, $COLUMN_LOCATION_IS_LANDMARK,
                $COLUMN_LOCATION_DESCRIPTION, $COLUMN_LOCATION_IMAGE_UUID,
                $COLUMN_LOCATION_IS_MULTI_FAMILY, $COLUMN_LOCATION_PROPERTIES
            )
            SELECT
                $COLUMN_UUID, $COLUMN_CREATION_DATE, $COLUMN_TIME_ZONE,
                $COLUMN_LOCATION_TYPE_ID, $COLUMN_LOCATION_GPS_ACCURACY,
                $COLUMN_LOCATION_LATITUDE, $COLUMN_LOCATION_LONGITUDE,
                $COLUMN_LOCATION_ALTITUDE, $COLUMN_LOCATION_IS_LANDMARK,
                $COLUMN_LOCATION_DESCRIPTION, '' AS $COLUMN_LOCATION_IMAGE_UUID,
                $COLUMN_LOCATION_IS_MULTI_FAMILY, $COLUMN_LOCATION_PROPERTIES
            FROM ${TABLE_LOCATION}_old
            """)

            // Migrate images
            val cursor = db.rawQuery("SELECT $COLUMN_UUID, $COLUMN_LOCATION_IMAGE_DATA FROM ${TABLE_LOCATION}_old", null)
            while (cursor.moveToNext()) {
                val locationUuid = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_UUID))
                val imageData = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_LOCATION_IMAGE_DATA))

                if (!imageData.isNullOrEmpty()) {
                    ImageDAO.instance().createImage(Image(locationUuid, imageData))?.let { image ->
                        db.execSQL(
                            "UPDATE $TABLE_LOCATION SET $COLUMN_LOCATION_IMAGE_UUID = ? WHERE $COLUMN_UUID = ?",
                            arrayOf(image.uuid, locationUuid)
                        )
                    }
                }
            }
            cursor.close()

            db.execSQL("DROP TABLE ${TABLE_LOCATION}_old")

            // ----------------------------
            // 3. Create Breadcrumb table
            // ----------------------------
            val createTableBreadcrumb = """
            CREATE TABLE $TABLE_BREADCRUMB (
                $COLUMN_UUID $COLUMN_UUID_TYPE,
                $COLUMN_CREATION_DATE INTEGER,
                $COLUMN_ENUM_AREA_UUID TEXT,
                $COLUMN_LATITUDE REAL,
                $COLUMN_LONGITUDE REAL,
                $COLUMN_GROUP_ID TEXT
            ) WITHOUT ROWID
            """.trimIndent()
            db.execSQL(createTableBreadcrumb)

            // ----------------------------
            // 4. Update dbVersion in Config
            // ----------------------------
            val newDbVersion = 321
            val contentValues = ContentValues().apply {
                put(COLUMN_CONFIG_DB_VERSION, newDbVersion)
            }
            db.update(TABLE_CONFIG, contentValues, null, null)

            // ----------------------------
            // 5. Commit transaction
            // ----------------------------
            db.setTransactionSuccessful()
        } catch (ex: Exception) {
            Log.d("xxx", "Migration from DB 314 to 321 FAILED: ${ex.message}")
            throw ex // optional: rethrow so Android knows migration failed
        } finally {
            db.endTransaction()
        }
    }

    fun dropAllTables( db: SQLiteDatabase )
    {
        try
        {
            db.execSQL("DROP TABLE IF EXISTS $TABLE_USER")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_CONFIG")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_STUDY")
            db.execSQL("DROP TABLE IF EXISTS $CONNECTOR_TABLE_CONFIG__STUDY")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_FIELD")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_RULE")
            db.execSQL("DROP TABLE IF EXISTS `$TABLE_FILTER`")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_FILTEROPERATOR")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_ENUM_AREA")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_ENUMERATION_TEAM")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_COLLECTION_TEAM")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_FIELD_DATA")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_FIELD_DATA_OPTION")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_LAT_LON")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_LOCATION")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_ENUMERATION_ITEM")
            db.execSQL("DROP TABLE IF EXISTS $CONNECTOR_TABLE_ENUM_AREA__LAT_LON")
            db.execSQL("DROP TABLE IF EXISTS $CONNECTOR_TABLE_ENUMERATION_TEAM__LAT_LON")
            db.execSQL("DROP TABLE IF EXISTS $CONNECTOR_TABLE_COLLECTION_TEAM__LAT_LON")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_FIELD_OPTION")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_MAP_TILE_REGION")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_BREADCRUMB")

            db.execSQL("DROP TABLE IF EXISTS $CONNECTOR_TABLE_FIELD__FIELD_OPTION")
            db.execSQL("DROP TABLE IF EXISTS $CONNECTOR_TABLE_FIELD_DATA__FIELD_DATA_OPTION")
            db.execSQL("DROP TABLE IF EXISTS $CONNECTOR_TABLE_RULE__FIELD_DATA_OPTION")
            db.execSQL("DROP TABLE IF EXISTS $CONNECTOR_TABLE_LOCATION__ENUM_AREA")
            db.execSQL("DROP TABLE IF EXISTS $CONNECTOR_TABLE_LOCATION__CONFIG")
            db.execSQL("DROP TABLE IF EXISTS $CONNECTOR_TABLE_LOCATION__ENUMERATION_TEAM")
            db.execSQL("DROP TABLE IF EXISTS $CONNECTOR_TABLE_LOCATION__COLLECTION_TEAM")

            onCreate(db)
        }
        catch (ex:Exception)
        {
            Log.d( "xxx", "Drop All tables FAILED" )
        }
    }

    companion object
    {
        private const val DATABASE_NAME = "GPSSampleDB.db"

        const val COLUMN_CID = "cid"
        const val COLUMN_CID_TYPE = " INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL"

        const val COLUMN_UUID = "uuid"
        const val COLUMN_VERSION = "version"
        const val COLUMN_UUID_TYPE = " TEXT PRIMARY KEY NOT NULL"

        const val COLUMN_TIME_ZONE = "time_zone"
        const val COLUMN_CREATION_DATE = "creation_date"

        // foreign key columns
        const val COLUMN_CONFIG_UUID = "config_uuid"
        const val COLUMN_STUDY_UUID = "study_uuid"
        const val COLUMN_FIELD_UUID = "field_uuid"
        const val COLUMN_FIELD_OPTION_UUID = "field_option_uuid"
        const val COLUMN_FIELD_DATA_UUID = "field_data_uuid"
        const val COLUMN_FIELD_DATA_OPTION_UUID = "field_data_option_uuid"
        const val COLUMN_RULE_UUID = "rule_uuid"
        const val COLUMN_FILTER_UUID = "filter_uuid"
        const val COLUMN_ENUM_AREA_UUID = "enum_area_uuid"
        const val COLUMN_ENUMERATION_TEAM_UUID = "enumeration_team_uuid"
        const val COLUMN_COLLECTION_TEAM_UUID = "collection_team_uuid"
        const val COLUMN_OPERATOR_ID = "operator_id"
        const val COLUMN_LOCATION_UUID = "location_uuid"
        const val COLUMN_ENUMERATION_ITEM_UUID = "enumeration_item_uuid"
        const val COLUMN_LAT_LON_UUID = "lat_lon_uuid"

        // Connector Tables
        const val CONNECTOR_TABLE_CONFIG__STUDY = "config__study"
        const val CONNECTOR_TABLE_FIELD__FIELD_OPTION = "field__field_option"
        const val CONNECTOR_TABLE_LOCATION__ENUM_AREA = "location__enum_area"
        const val CONNECTOR_TABLE_LOCATION__CONFIG = "location__config"
        const val CONNECTOR_TABLE_LOCATION__ENUMERATION_TEAM = "location__enumeration_team"
        const val CONNECTOR_TABLE_LOCATION__COLLECTION_TEAM = "location__collection_team"
        const val CONNECTOR_TABLE_FIELD_DATA__FIELD_DATA_OPTION = "field_data__field_data_option"
        const val CONNECTOR_TABLE_ENUM_AREA__LAT_LON = "enum_area__lat_lon"
        const val CONNECTOR_TABLE_ENUMERATION_TEAM__LAT_LON = "enumeration_team__lat_lon"
        const val CONNECTOR_TABLE_COLLECTION_TEAM__LAT_LON = "collection_team__lat_lon"
        const val CONNECTOR_TABLE_RULE__FIELD_DATA_OPTION = "rule__field_data_option"

        // User Table
        const val TABLE_USER = "user"
        const val COLUMN_USER_ROLE = "user_role"
        const val COLUMN_USER_NAME = "user_name"
        const val COLUMN_USER_RECOVERY_QUESTION = "user_recover_question"
        const val COLUMN_USER_RECOVERY_ANSWER = "user_recovery_answer"
        const val COLUMN_USER_IS_ONLINE = "user_is_online"

        // Config Table
        const val TABLE_CONFIG = "config"
        const val COLUMN_CONFIG_NAME = "config_name"
        const val COLUMN_CONFIG_DB_VERSION = "db_version"
        const val COLUMN_CONFIG_MAP_ENGINE_INDEX = "config_map_engine_index"
        const val COLUMN_CONFIG_DISTANCE_FORMAT_INDEX = "config_distance_format_index"
        const val COLUMN_CONFIG_DATE_FORMAT_INDEX = "config_date_format_index"
        const val COLUMN_CONFIG_TIME_FORMAT_INDEX = "config_time_format_index"
        const val COLUMN_CONFIG_MIN_GPS_PRECISION = "config_min_gps_precision"
        const val COLUMN_CONFIG_ENCRYPTION_PASSWORD = "config_encryption_password"
        const val COLUMN_CONFIG_ALLOW_SUPERVISOR_EDITS = "config_allow_supervisor_edits"
        const val COLUMN_CONFIG_ALLOW_MANUAL_LOCATION_ENTRY = "config_allow_manual_location_entry"
        const val COLUMN_CONFIG_SUBADDRESS_IS_REQUIRED = "config_subaddress_is_required"
        const val COLUMN_CONFIG_AUTO_INCREMENT_SUBADDRESS = "config_auto_increment_subaddress"
        const val COLUMN_CONFIG_PROXIMITY_WARNING_IS_ENABLED = "config_proximity_warning_is_enabled"
        const val COLUMN_CONFIG_PROXIMITY_WARNING_VALUE = "config_proximity_warning_value"
        const val COLUMN_CONFIG_GEOFENCE_IS_ENABLED = "config_geofence_is_enabled"
        const val COLUMN_CONFIG_GEOFENCE_BUFFER_VALUE = "config_geofence_buffer_value"
        const val COLUMN_CONFIG_IS_ARCHIVED = "config_is_archived"
        const val COLUMN_CONFIG_VALID_USERS = "config_valid_users"

        // Study Table
        const val TABLE_STUDY = "study"
        const val COLUMN_STUDY_NAME = "study_name"
        const val COLUMN_STUDY_SAMPLING_METHOD_INDEX = "study_sampling_method_index"
        const val COLUMN_STUDY_SAMPLE_SIZE = "study_sample_size"
        const val COLUMN_STUDY_SAMPLE_SIZE_INDEX = "study_sample_size_index"
        const val COLUMN_STUDY_SUBSET_SAMPLE_NAME = "study_subset_sample_name"
        const val COLUMN_STUDY_SUBSET_SAMPLE_SIZE = "study_subset_sample_size"
        const val COLUMN_STUDY_SUBSET_SAMPLE_SIZE_INDEX = "study_subset_sample_size_index"
        const val COLUMN_STUDY_MAX_REPLACEMENTS = "study_max_replacements"
        const val COLUMN_STUDY_SKIP_FIELD_UUID = "study_skip_field_uuid"
        const val COLUMN_STUDY_COLLECTION_APP = "study_collection_app"

        // Strata table
        const val TABLE_STRATA = "strata"
        const val COLUMN_STRATA_NAME = "strata_name"
        const val COLUMN_STRATA_SAMPLE_SIZE = "strata_sample_size"
        const val COLUMN_STRATA_SAMPLE_TYPE_INDEX = "strata_sample_type_index"
        const val COLUMN_STRATA_UUID = "strata_uuid"

        // Field Table
        const val TABLE_FIELD = "field"
        const val COLUMN_FIELD_NAME = "field_name"
        const val COLUMN_FIELD_INDEX = "field_index"
        const val COLUMN_FIELD_PARENT_UUID = "field_parent_uuid"
        const val COLUMN_FIELD_TYPE_INDEX = "field_type_index"
        const val COLUMN_FIELD_PII = "field_pii"
        const val COLUMN_FIELD_REQUIRED = "field_required"
        const val COLUMN_FIELD_INTEGER_ONLY = "field_integer_only"
        const val COLUMN_FIELD_NUMBER_OF_RESIDENTS = "field_number_of_residents"
        const val COLUMN_FIELD_DATE = "field_date"
        const val COLUMN_FIELD_TIME = "field_time"
        const val COLUMN_FIELD_MINIMUM = "field_minimum"
        const val COLUMN_FIELD_MAXIMUM = "field_maximum"
        const val COLUMN_FIELD_IS_COLLECTION_FIELD = "is_collection_field"

        const val TABLE_FIELD_OPTION = "field_option"
        const val COLUMN_FIELD_OPTION_NAME = "field_option_name"

        // Rule Table
        const val TABLE_RULE = "rule"
        const val COLUMN_RULE_NAME = "rule_name"
        const val COLUMN_RULE_VALUE = "rule_value"
        const val COLUMN_RULE_IS_SUBSET_RULE = "rule_is_subset_rule"
        const val COLUMN_FILTEROPERATOR_UUID = "filter_operator_uuid"

        // Filter Table
        const val TABLE_FILTER = "filter"
        const val COLUMN_FILTER_NAME = "filter_name"
        const val COLUMN_FILTER_SAMPLE_SIZE = "filter_sample_size"
        const val COLUMN_FILTER_SAMPLE_TYPE_INDEX = "filter_sample_type_index"

        // FilterOperator
        const val TABLE_FILTEROPERATOR = "filteroperator"
        const val COLUMN_FILTEROPERATOR_ORDER = "operator_order"
        const val COLUMN_CONNECTOR = "connector"
        const val COLUMN_FIRST_RULE_UUID = "first_rule_uuid"
        const val COLUMN_SECOND_RULE_UUID = "second_rule_uuid"

        // EnumArea Table
        const val TABLE_ENUM_AREA = "enum_area"
        const val COLUMN_ENUM_AREA_NAME = "enum_area_name"
        const val COLUMN_ENUM_AREA_MBTILESPATH = "enum_area_mbtilespath"
        const val COLUMN_ENUM_AREA_MBTILESSIZE = "enum_area_mbtilessize"
        const val COLUMN_ENUM_AREA_SAMPLE_SIZE = "enum_area_sample_size"

        // EnumerationTeam Table
        const val TABLE_ENUMERATION_TEAM = "enumeration_team"
        const val COLUMN_ENUMERATION_TEAM_NAME = "enumeration_team_name"

        // CollectionTeam Table
        const val TABLE_COLLECTION_TEAM = "collection_team"
        const val COLUMN_COLLECTION_TEAM_NAME = "collection_team_name"

        // Location Table
        const val TABLE_LOCATION = "location"
        const val COLUMN_LOCATION_TYPE_ID = "location_type_id"
        const val COLUMN_LOCATION_GPS_ACCURACY = "location_gps_accuracy"
        const val COLUMN_LOCATION_LATITUDE = "location_latitude"
        const val COLUMN_LOCATION_LONGITUDE = "location_longitude"
        const val COLUMN_LOCATION_ALTITUDE = "location_altitude"
        const val COLUMN_LOCATION_IS_LANDMARK = "location_is_landmark"
        const val COLUMN_LOCATION_DESCRIPTION = "location_description"
        const val COLUMN_LOCATION_IMAGE_DATA = "location_image_data"
        const val COLUMN_LOCATION_IMAGE_UUID = "location_image_uuid"
        const val COLUMN_LOCATION_IS_MULTI_FAMILY = "location_is_multi_family"
        const val  COLUMN_LOCATION_PROPERTIES = "location_properties"

        // EnumerationItem Table
        const val TABLE_ENUMERATION_ITEM = "enumeration_item"
        const val COLUMN_ENUMERATION_ITEM_SUB_ADDRESS = "enumeration_item_sub_address"
        const val COLUMN_ENUMERATION_ITEM_SAMPLE_INDEX = "enumeration_item_sample_index"
        const val COLUMN_ENUMERATION_ITEM_ENUMERATOR_NAME = "enumeration_item_enumerator_name"
        const val COLUMN_ENUMERATION_ITEM_ENUMERATION_STATE = "enumeration_item_enumeration_state"
        const val COLUMN_ENUMERATION_ITEM_ENUMERATION_DATE = "enumeration_item_enumeration_date"
        const val COLUMN_ENUMERATION_ITEM_ENUMERATION_INCOMPLETE_REASON = "enumeration_item_enumeration_incomplete_reason"
        const val COLUMN_ENUMERATION_ITEM_ENUMERATION_NOTES = "enumeration_item_enumeration_notes"
        const val COLUMN_ENUMERATION_ITEM_ENUMERATION_ELIGIBLE_FOR_SAMPLING = "enumeration_item_enumeration_eligible_for_sampling"
        const val COLUMN_ENUMERATION_ITEM_ENUMERATION_ELIGIBLE_FOR_SUBSET_SAMPLING = "enumeration_item_enumeration_eligible_for_subset_sampling"
        const val COLUMN_ENUMERATION_ITEM_SAMPLING_STATE = "enumeration_item_sampling_state"
        const val COLUMN_ENUMERATION_ITEM_SUBSET_SAMPLING_STATE = "enumeration_item_subset_sampling_state"
        const val COLUMN_ENUMERATION_ITEM_COLLECTOR_NAME = "enumeration_item_collector_name"
        const val COLUMN_ENUMERATION_ITEM_COLLECTION_STATE = "enumeration_item_collection_state"
        const val COLUMN_ENUMERATION_ITEM_COLLECTION_DATE = "enumeration_item_collection_date"
        const val COLUMN_ENUMERATION_ITEM_COLLECTION_INCOMPLETE_REASON = "enumeration_item_collection_incomplete_reason"
        const val COLUMN_ENUMERATION_ITEM_COLLECTION_NOTES = "enumeration_item_collection_notes"
        const val COLUMN_ENUMERATION_ITEM_REVIEW_STATUS = "enumeration_item_review_status"
        const val COLUMN_ENUMERATION_ITEM_EXCLUSION_REASON = "enumeration_item_exclusion_reason"
        const val COLUMN_ENUMERATION_ITEM_EXCLUSION_NOTES = "enumeration_item_exclusion_notes"
        const val COLUMN_ENUMERATION_ITEM_REPLACED_BY = "enumeration_item_replaced_by"
        const val COLUMN_ENUMERATION_ITEM_REPLACEMENT_FOR = "enumeration_item_replacement_for"
        const val COLUMN_ENUMERATION_ITEM_REPLACEMENT_REASON = "enumeration_item_replacement_reason"
        const val COLUMN_ENUMERATION_ITEM_ODK_RECORD_URI = "enumeration_item_odk_record_uri"

        const val TABLE_FIELD_DATA = "field_data"
        const val COLUMN_FIELD_DATA_TEXT_VALUE = "field_data_text_value"
        const val COLUMN_FIELD_DATA_NUMBER_VALUE = "field_data_number_value"
        const val COLUMN_FIELD_DATA_DATE_VALUE = "field_data_date_value"
        const val COLUMN_FIELD_DATA_DROPDOWN_INDEX = "field_data_dropdown_index"
        const val COLUMN_FIELD_DATA_BLOCK_NUMBER = "field_data_block_number"

        const val TABLE_FIELD_DATA_OPTION = "field_data_option"
        const val COLUMN_FIELD_DATA_OPTION_NAME = "field_data_option_name"
        const val COLUMN_FIELD_DATA_OPTION_VALUE = "field_data_option_value"

        const val TABLE_MAP_TILE_REGION = "map_tile_region"
        const val COLUMN_NORTH_EAST_LAT = "north_east_lat"
        const val COLUMN_NORTH_EAST_LON = "north_east_lon"
        const val COLUMN_SOUTH_WEST_LAT = "south_west_lat"
        const val COLUMN_SOUTH_WEST_LON = "south_west_lon"

        const val TABLE_LAT_LON = "lat_lon"
        const val COLUMN_LAT = "lat"
        const val COLUMN_LON = "lon"

        const val TABLE_BREADCRUMB = "breadcrumb"
        const val COLUMN_LATITUDE = "latitude"
        const val COLUMN_LONGITUDE = "longitude"
        const val COLUMN_GROUP_ID = "group_id"

        // DAO's
        private lateinit var _userDAO: UserDAO
        private lateinit var _configDAO: ConfigDAO
        private lateinit var _studyDAO: StudyDAO
        private lateinit var _strataDAO: StrataDAO
        private lateinit var _fieldDAO: FieldDAO
        private lateinit var _fieldOptionDAO: FieldOptionDAO
        private lateinit var _ruleDAO: RuleDAO
        private lateinit var _filterDAO: FilterDAO
        private lateinit var _enumAreaDAO: EnumAreaDAO
        private lateinit var _enumerationTeamDAO: EnumerationTeamDAO
        private lateinit var _collectionTeamDAO: CollectionTeamDAO
        private lateinit var _fieldDataDAO: FieldDataDAO
        private lateinit var _fieldDataOptionDAO: FieldDataOptionDAO
        private lateinit var _latLonDAO: LatLonDAO
        private lateinit var _locationDAO: LocationDAO
        private lateinit var _enumerationItemDAO: EnumerationItemDAO
        private lateinit var _mapTileRegionDAO: MapTileRegionDAO
        private lateinit var _breadcrumbDAO: BreadcrumbDAO

        val userDAO get() = _userDAO
        val configDAO get() = _configDAO
        val studyDAO get() = _studyDAO
        val strataDAO get() = _strataDAO
        val fieldDAO get() = _fieldDAO
        val fieldOptionDAO get() = _fieldOptionDAO
        val ruleDAO get() = _ruleDAO
        val filterDAO get() = _filterDAO
        val enumAreaDAO get() = _enumAreaDAO
        val enumerationTeamDAO get() = _enumerationTeamDAO
        val collectionTeamDAO get() = _collectionTeamDAO
        val fieldDataDAO get() = _fieldDataDAO
        val fieldDataOptionDAO get() = _fieldDataOptionDAO
        val latLonDAO get() = _latLonDAO
        val locationDAO get() = _locationDAO
        val enumerationItemDAO get() = _enumerationItemDAO
        val mapTileRegionDAO get() = _mapTileRegionDAO
        val breadcrumbDAO get() = _breadcrumbDAO

        // creation/access methods

        private var _instance: DAO? = null

        fun instance() : DAO
        {
            return _instance!!
        }

        fun deleteAll( includingUserTable: Boolean = false )
        {
            _instance?.let {
                val db = it.writableDatabase

                if (includingUserTable)
                {
                    db.execSQL("DELETE FROM $TABLE_USER")
                }

                db.execSQL("DELETE FROM $TABLE_CONFIG")
                db.execSQL("DELETE FROM $TABLE_ENUM_AREA")
                db.execSQL("DELETE FROM $TABLE_STUDY")
                db.execSQL("DELETE FROM $CONNECTOR_TABLE_CONFIG__STUDY")
                db.execSQL("DELETE FROM $TABLE_FIELD")
                db.execSQL("DELETE FROM $TABLE_FIELD_OPTION")
                db.execSQL("DELETE FROM $CONNECTOR_TABLE_FIELD__FIELD_OPTION")
                db.execSQL("DELETE FROM $TABLE_RULE")
                db.execSQL("DELETE FROM `$TABLE_FILTER`")
                db.execSQL("DELETE FROM $TABLE_FILTEROPERATOR")
                db.execSQL("DELETE FROM $TABLE_ENUMERATION_TEAM")
                db.execSQL("DELETE FROM $TABLE_COLLECTION_TEAM")
                db.execSQL("DELETE FROM $TABLE_LOCATION")
                db.execSQL("DELETE FROM $CONNECTOR_TABLE_LOCATION__ENUM_AREA")
                db.execSQL("DELETE FROM $CONNECTOR_TABLE_LOCATION__CONFIG")
                db.execSQL("DELETE FROM $CONNECTOR_TABLE_LOCATION__ENUMERATION_TEAM")
                db.execSQL("DELETE FROM $CONNECTOR_TABLE_LOCATION__COLLECTION_TEAM")
                db.execSQL("DELETE FROM $TABLE_ENUMERATION_ITEM")
                db.execSQL("DELETE FROM $TABLE_FIELD_DATA")
                db.execSQL("DELETE FROM $TABLE_FIELD_DATA_OPTION")
                db.execSQL("DELETE FROM $CONNECTOR_TABLE_FIELD_DATA__FIELD_DATA_OPTION")
                db.execSQL("DELETE FROM $CONNECTOR_TABLE_RULE__FIELD_DATA_OPTION")
                db.execSQL("DELETE FROM $TABLE_LAT_LON")
                db.execSQL("DELETE FROM $CONNECTOR_TABLE_ENUM_AREA__LAT_LON")
                db.execSQL("DELETE FROM $CONNECTOR_TABLE_ENUMERATION_TEAM__LAT_LON")
                db.execSQL("DELETE FROM $CONNECTOR_TABLE_COLLECTION_TEAM__LAT_LON")
                db.execSQL("DELETE FROM $TABLE_MAP_TILE_REGION")
                db.execSQL("DELETE FROM $TABLE_BREADCRUMB")

                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$TABLE_CONFIG'")
                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$TABLE_ENUM_AREA'")
                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$TABLE_STUDY'")
                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$CONNECTOR_TABLE_CONFIG__STUDY'")
                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$TABLE_FIELD'")
                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$TABLE_FIELD_OPTION'")
                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$CONNECTOR_TABLE_FIELD__FIELD_OPTION'")
                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$TABLE_RULE'")
                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$TABLE_FILTER'")
                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$TABLE_FILTEROPERATOR'")
                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$TABLE_ENUMERATION_TEAM'")
                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$TABLE_COLLECTION_TEAM'")
                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$TABLE_LOCATION'")
                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$CONNECTOR_TABLE_LOCATION__ENUM_AREA'")
                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$CONNECTOR_TABLE_LOCATION__CONFIG'")
                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$CONNECTOR_TABLE_LOCATION__ENUMERATION_TEAM'")
                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$CONNECTOR_TABLE_LOCATION__COLLECTION_TEAM'")
                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$TABLE_ENUMERATION_ITEM'")
                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$TABLE_FIELD_DATA'")
                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$TABLE_FIELD_DATA_OPTION'")
                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$CONNECTOR_TABLE_FIELD_DATA__FIELD_DATA_OPTION'")
                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$CONNECTOR_TABLE_RULE__FIELD_DATA_OPTION'")
                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$TABLE_LAT_LON'")
                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$CONNECTOR_TABLE_ENUM_AREA__LAT_LON'")
                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$CONNECTOR_TABLE_ENUMERATION_TEAM__LAT_LON'")
                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$CONNECTOR_TABLE_COLLECTION_TEAM__LAT_LON'")
                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$TABLE_MAP_TILE_REGION'")
                db.execSQL("DELETE FROM SQLITE_SEQUENCE where name='$TABLE_BREADCRUMB'")

                db.close()
            }
        }

        fun createSharedInstance( context: Context ): DAO
        {
            if (_instance == null)
            {
                _instance = DAO( context, null, null, DATABASE_VERSION )

                _userDAO = UserDAO( _instance!! )
                _configDAO = ConfigDAO( _instance!! )
                _studyDAO = StudyDAO( _instance!! )
                _strataDAO = StrataDAO( _instance!! )
                _fieldDAO = FieldDAO( _instance!! )
                _fieldOptionDAO = FieldOptionDAO( _instance!! )
                _ruleDAO = RuleDAO( _instance!! )
                _filterDAO = FilterDAO( _instance!! )
                _enumAreaDAO = EnumAreaDAO( _instance!! )
                _enumerationTeamDAO = EnumerationTeamDAO( _instance!! )
                _collectionTeamDAO = CollectionTeamDAO( _instance!! )
                _fieldDataDAO = FieldDataDAO( _instance!! )
                _fieldDataOptionDAO = FieldDataOptionDAO( _instance!! )
                _latLonDAO = LatLonDAO( _instance!! )
                _locationDAO = LocationDAO( _instance!! )
                _enumerationItemDAO = EnumerationItemDAO( _instance!! )
                _mapTileRegionDAO = MapTileRegionDAO( _instance!! )
                _breadcrumbDAO = BreadcrumbDAO( _instance!! )
            }

//            logSchema()
//            logTables()

            return _instance!!
        }

        fun logTables()
        {
            val db = instance().writableDatabase

            val cursor = db.rawQuery(
                "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'",
                null
            )

            cursor.use { tables ->
                while (tables.moveToNext())
                {
                    val tableName = tables.getString(0)

                    Log.d("xxx", "===== TABLE: $tableName =====")

                    db.rawQuery("SELECT * FROM `$tableName`", null).use { rows ->
                        while (rows.moveToNext())
                        {
                            val row = (0 until rows.columnCount).joinToString(" | ") { i ->
                                "${rows.getColumnName(i)}=${rows.getString(i)}"
                            }

                            Log.d("xxx", row)
                        }
                    }
                }
            }
        }

        fun logSchema()
        {
            val cursor = DAO.instance().writableDatabase.rawQuery("SELECT name, sql FROM sqlite_master WHERE type='table' ORDER BY name", null)

            while (cursor.moveToNext())
            {
                val tableName = cursor.getString(0)
                val createSql = cursor.getString(1)
                Log.d("xxx", "$createSql\n")
            }

            cursor.close()
        }

        fun log( msg: String )
        {
            Log.d( "xxx", msg )
        }

        const val DATABASE_VERSION = 326
    }
}