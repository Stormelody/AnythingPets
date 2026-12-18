package com.ikuka.tide.platform

import com.pico.spatial.ui.platform.stub.SpatialLaunchActivity

class LaunchActivity : SpatialLaunchActivity(){
    companion object { var active:LaunchActivity?=null; private set }
    private var pending:Int?=null
    fun requestInput(permission:String,code:Int){
        pending=code
        requestPermissions(arrayOf(permission),code)
    }
    fun awaiting(code:Int)=pending==code
    override fun onRequestPermissionsResult(requestCode:Int,permissions:Array<out String>,grantResults:IntArray){
        super.onRequestPermissionsResult(requestCode,permissions,grantResults)
        if(pending==requestCode)pending=null
    }
    override fun onResume(){super.onResume(); active=this}
    override fun onDestroy(){if(active===this)active=null;super.onDestroy()}
}
