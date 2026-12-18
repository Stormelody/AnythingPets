package com.ikuka.tide.platform

import com.pico.spatial.ui.platform.stub.SpatialLaunchActivity

class LaunchActivity : SpatialLaunchActivity(){
    companion object { var active:LaunchActivity?=null; private set }
    override fun onResume(){super.onResume(); active=this}
    override fun onDestroy(){if(active===this)active=null;super.onDestroy()}
}
